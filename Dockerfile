# ========================================================
# REIGN ELECTRONICS & MALI MALI — ENTERPRISE DOCKERFILE
# Production container for unified backend API & web storefront
# ========================================================

FROM python:3.13-slim

# Prevent Python from writing pyc files and buffering stdout/stderr
ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    PORT=5000 \
    FLASK_APP=backend/run.py \
    FRONTEND_DIR=/app/EstateAgency

WORKDIR /app

# Install system dependencies
RUN apt-get update && apt-get install -y --no-install-recommends \
    curl \
    libpq5 \
    && rm -rf /var/lib/apt/lists/*

# Install Python dependencies first for caching
COPY backend/requirements.txt /app/backend/
RUN pip install --no-cache-dir --upgrade pip && \
    pip install --no-cache-dir -r /app/backend/requirements.txt

# Copy application code
COPY EstateAgency/ /app/EstateAgency/
COPY backend/ /app/backend/

# Create non-root system user for production security
RUN useradd -m -u 1000 reignuser && \
    chown -R reignuser:reignuser /app

USER reignuser

EXPOSE 5000

# Container health check endpoint
HEALTHCHECK --interval=30s --timeout=5s --start-period=15s --retries=3 \
    CMD curl -f http://localhost:${PORT}/api/health || exit 1

WORKDIR /app/backend
CMD ["gunicorn", "-c", "gunicorn.conf.py", "wsgi:app"]
