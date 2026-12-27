import os
import unittest

os.environ.setdefault("APP_ENV", "production")
os.environ.setdefault("FLASK_DEBUG", "False")

from app.config import Config


class AppSecurityConfigTests(unittest.TestCase):
    def test_secret_keys_are_not_legacy_hardcoded_defaults(self):
        self.assertNotEqual(
            Config.SECRET_KEY,
            "reign-electronics-mali-mali-super-secret-key-2026",
        )
        self.assertNotEqual(
            Config.JWT_SECRET_KEY,
            "reign-jwt-auth-secret-key-nakuru-molo-2026",
        )

    def test_security_flags_are_enabled_in_production(self):
        self.assertTrue(getattr(Config, "SESSION_COOKIE_HTTPONLY", False))
        self.assertTrue(getattr(Config, "SESSION_COOKIE_SECURE", False))
        self.assertIn(getattr(Config, "SESSION_COOKIE_SAMESITE", ""), {"Lax", "Strict", "None"})


if __name__ == "__main__":
    unittest.main()
