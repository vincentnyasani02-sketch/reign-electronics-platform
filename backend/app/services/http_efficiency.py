import gzip
import io
from flask import request, Response, jsonify

def conditional_etag_response(etag_version, data_producer, max_age=60):
    """
    Implements HTTP 304 Not Modified conditional response for ultra-fast, zero-payload responses.
    If client's If-None-Match matches etag_version, skips database fetch and returns HTTP 304 immediately.
    """
    etag_header = f'"{etag_version}"'
    client_etag = request.headers.get('If-None-Match')

    # If client has valid cached copy, return 304 immediately
    if client_etag and client_etag.strip() in (etag_header, etag_version):
        res = Response(status=304)
        res.headers['ETag'] = etag_header
        res.headers['Cache-Control'] = f'public, max-age={max_age}, stale-while-revalidate={max_age * 2}'
        res.headers['X-Reign-Efficiency'] = '304-NOT-MODIFIED'
        return res

    # Otherwise produce data and return 200 with ETag
    data = data_producer()
    response = jsonify(data)
    response.headers['ETag'] = etag_header
    response.headers['Cache-Control'] = f'public, max-age={max_age}, stale-while-revalidate={max_age * 2}'
    response.headers['X-Reign-Efficiency'] = '200-FRESH-DATA'
    return response, 200

def apply_compression(response):
    """
    Gzip compression middleware for Flask after_request.
    Compresses large responses (>500 bytes) on the fly for clients that support gzip.
    Reduces payload size by ~70-85%.
    """
    # Skip if error or already compressed or direct streaming
    if (
        response.status_code < 200 or
        response.status_code >= 300 or
        response.direct_passthrough or
        'Content-Encoding' in response.headers
    ):
        return response

    # Only compress text, json, html, css, js, xml
    content_type = response.headers.get('Content-Type', '')
    compressible_types = (
        'application/json',
        'text/html',
        'text/css',
        'application/javascript',
        'text/javascript',
        'text/plain',
        'application/xml'
    )
    if not any(ct in content_type for ct in compressible_types):
        return response

    accept_encoding = request.headers.get('Accept-Encoding', '')
    if 'gzip' not in accept_encoding.lower():
        return response

    response_data = response.get_data()
    if len(response_data) < 500:
        return response

    # Compress with gzip
    compressed_data = gzip.compress(response_data, compresslevel=6)
    response.set_data(compressed_data)
    response.headers['Content-Encoding'] = 'gzip'
    response.headers['Content-Length'] = len(compressed_data)
    response.headers['Vary'] = 'Accept-Encoding'
    response.headers['X-Reign-Compression'] = f'{round((1 - len(compressed_data)/len(response_data))*100, 1)}% saved'

    return response

def add_static_cache_headers(response, filename):
    """
    Applies aggressive browser caching headers for static assets (CSS, JS, fonts, images).
    HTML files get no-cache to guarantee instantaneous visibility of frontend updates.
    """
    lower_f = filename.lower()
    if lower_f.endswith(('.woff', '.woff2', '.ttf', '.eot', '.svg', '.png', '.jpg', '.jpeg', '.webp', '.ico', '.apk')):
        # Cache heavy static binary assets for 7 days
        response.headers['Cache-Control'] = 'public, max-age=604800, stale-while-revalidate=86400'
    elif lower_f.endswith(('.css', '.js', '.html', '.htm')) or lower_f == '':
        # CSS, JS, and HTML must be validated immediately so updates reflect instantly!
        response.headers['Cache-Control'] = 'no-cache, must-revalidate'
    return response
