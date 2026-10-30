import time
import json
import zlib
import functools
import threading
import logging
from flask import request

logger = logging.getLogger("ReignCache")

class CacheEntry:
    __slots__ = ('value', 'expires_at', 'tags', 'compressed', 'hits', 'created_at')

    def __init__(self, value, expires_at, tags=None, compressed=False):
        self.value = value
        self.expires_at = expires_at
        self.tags = set(tags) if tags else set()
        self.compressed = compressed
        self.hits = 0
        self.created_at = time.time()

class CacheService:
    """
    High-Performance, In-Memory Thread-Safe Cache with:
    - O(1) read/write lookups
    - Time-to-Live (TTL) expiration
    - Tag-based group invalidation (e.g. invalidating 'products' flushes all product queries)
    - Automatic memory compression for payloads > 2KB
    - LRU eviction protection
    - Cache telemetry and metrics
    """
    def __init__(self, max_size=5000, default_ttl=60):
        self._cache = {}
        self._tag_map = {}  # tag -> set(keys)
        self._lock = threading.RLock()
        self._max_size = max_size
        self._default_ttl = default_ttl
        self._hits = 0
        self._misses = 0
        self._evictions = 0

    def _compress_if_needed(self, value):
        try:
            serialized = json.dumps(value).encode('utf-8')
            if len(serialized) > 2048:
                compressed = zlib.compress(serialized, level=6)
                return compressed, True
            return value, False
        except Exception:
            return value, False

    def _decompress(self, entry):
        if entry.compressed:
            try:
                decompressed = zlib.decompress(entry.value).decode('utf-8')
                return json.loads(decompressed)
            except Exception as e:
                logger.error(f"Decompression error: {e}")
                return None
        return entry.value

    def get(self, key, default=None):
        now = time.time()
        with self._lock:
            entry = self._cache.get(key)
            if entry is None:
                self._misses += 1
                return default

            if entry.expires_at and entry.expires_at < now:
                # Expired
                self._remove_key(key)
                self._misses += 1
                return default

            entry.hits += 1
            self._hits += 1
            return self._decompress(entry)

    def set(self, key, value, ttl=None, tags=None):
        ttl_seconds = ttl if ttl is not None else self._default_ttl
        expires_at = (time.time() + ttl_seconds) if ttl_seconds > 0 else 0
        processed_val, is_compressed = self._compress_if_needed(value)
        entry = CacheEntry(processed_val, expires_at, tags=tags, compressed=is_compressed)

        with self._lock:
            # Check capacity
            if len(self._cache) >= self._max_size and key not in self._cache:
                self._evict_lru()

            # Clean old tag mappings for this key
            old_entry = self._cache.get(key)
            if old_entry:
                for tag in old_entry.tags:
                    if tag in self._tag_map and key in self._tag_map[tag]:
                        self._tag_map[tag].remove(key)

            self._cache[key] = entry

            # Register new tags
            if tags:
                for tag in tags:
                    if tag not in self._tag_map:
                        self._tag_map[tag] = set()
                    self._tag_map[tag].add(key)

    def _remove_key(self, key):
        entry = self._cache.pop(key, None)
        if entry and entry.tags:
            for tag in entry.tags:
                if tag in self._tag_map and key in self._tag_map[tag]:
                    self._tag_map[tag].discard(key)
                    if not self._tag_map[tag]:
                        del self._tag_map[tag]

    def _evict_lru(self):
        # Evict item with fewest hits or oldest created_at
        if not self._cache:
            return
        sorted_keys = sorted(self._cache.keys(), key=lambda k: (self._cache[k].hits, self._cache[k].created_at))
        to_evict = sorted_keys[:max(1, len(sorted_keys) // 10)]
        for k in to_evict:
            self._remove_key(k)
            self._evictions += 1

    def delete(self, key):
        with self._lock:
            self._remove_key(key)

    def invalidate_tag(self, tag):
        """Invalidate all cache entries associated with a given tag."""
        with self._lock:
            keys_to_remove = set(self._tag_map.get(tag, []))
            for k in keys_to_remove:
                self._remove_key(k)
            if keys_to_remove:
                logger.info(f"Invalidated {len(keys_to_remove)} entries for tag '{tag}'")

    def invalidate_tags(self, *tags):
        with self._lock:
            for tag in tags:
                self.invalidate_tag(tag)

    def clear(self):
        with self._lock:
            self._cache.clear()
            self._tag_map.clear()
            logger.info("ReignCache cleared completely.")

    def stats(self):
        with self._lock:
            total_requests = self._hits + self._misses
            hit_ratio = round((self._hits / total_requests * 100), 2) if total_requests > 0 else 0.0
            return {
                "size": len(self._cache),
                "maxSize": self._max_size,
                "hits": self._hits,
                "misses": self._misses,
                "totalRequests": total_requests,
                "hitRatio": f"{hit_ratio}%",
                "evictions": self._evictions,
                "trackedTags": list(self._tag_map.keys())
            }

    def cached(self, ttl=60, tags=None, key_prefix="view"):
        """
        Decorator for caching Flask route function responses.
        Generates deterministic cache keys based on endpoint name + query params.
        """
        def decorator(f):
            @functools.wraps(f)
            def wrapper(*args, **kwargs):
                # Build key from request path + query parameters
                try:
                    query_string = request.query_string.decode('utf-8', errors='ignore')
                except Exception:
                    query_string = ""
                cache_key = f"{key_prefix}:{request.path}?{query_string}"

                cached_val = self.get(cache_key)
                if cached_val is not None:
                    # Return cached response dict or tuple
                    from flask import Response, make_response
                    if isinstance(cached_val, dict) and "__reign_resp__" in cached_val:
                        resp = make_response(cached_val["data"], cached_val["status"])
                        for h_key, h_val in cached_val.get("headers", {}).items():
                            resp.headers[h_key] = h_val
                        resp.headers["X-Reign-Cache"] = "HIT"
                        return resp
                    return cached_val

                # Execute original view function
                result = f(*args, **kwargs)

                # Store result
                try:
                    from flask import Response
                    if isinstance(result, tuple):
                        resp_obj, status_code = result[0], result[1]
                        headers = result[2] if len(result) > 2 else {}
                    else:
                        resp_obj, status_code, headers = result, 200, {}

                    # Only cache successful GET responses
                    if request.method == 'GET' and status_code in (200, 201):
                        data_to_store = None
                        if hasattr(resp_obj, 'get_json') and resp_obj.is_json:
                            data_to_store = resp_obj.get_data(as_text=True)
                        elif isinstance(resp_obj, (dict, list, str)):
                            data_to_store = resp_obj

                        if data_to_store is not None:
                            stored_envelope = {
                                "__reign_resp__": True,
                                "data": data_to_store,
                                "status": status_code,
                                "headers": {"Content-Type": "application/json"}
                            }
                            self.set(cache_key, stored_envelope, ttl=ttl, tags=tags)

                    if hasattr(resp_obj, 'headers'):
                        resp_obj.headers["X-Reign-Cache"] = "MISS"
                except Exception as e:
                    logger.warning(f"Failed to cache view result: {e}")

                return result
            return wrapper
        return decorator

# Global singleton cache instance
cache = CacheService(max_size=5000, default_ttl=60)
