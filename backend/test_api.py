import json
import unittest
from app import create_app, db

class ReignAPITestCase(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.app = create_app()
        cls.client = cls.app.test_client()

    def test_health_check(self):
        res = self.client.get('/api/health')
        self.assertEqual(res.status_code, 200)
        data = res.get_json()
        self.assertEqual(data.get('status'), 'healthy')

    def test_get_products(self):
        res = self.client.get('/api/products')
        self.assertEqual(res.status_code, 200)
        data = res.get_json()
        self.assertTrue(data.get('success'))
        self.assertGreater(data.get('count', 0), 0)

    def test_get_orders(self):
        res = self.client.get('/api/orders')
        self.assertEqual(res.status_code, 200)
        data = res.get_json()
        self.assertTrue(data.get('success'))
        self.assertGreater(data.get('count', 0), 0)

    def test_get_repairs(self):
        res = self.client.get('/api/repairs')
        self.assertEqual(res.status_code, 200)
        data = res.get_json()
        self.assertTrue(data.get('success'))
        self.assertGreater(data.get('count', 0), 0)

    def test_auth_login(self):
        # Step 1: Admin login triggers 2FA challenge
        payload = {"email": "admin@reignshop.com", "password": "admin123"}
        res = self.client.post('/api/auth/login', json=payload)
        self.assertEqual(res.status_code, 200)
        data = res.get_json()
        self.assertTrue(data.get('success'))
        self.assertTrue(data.get('require2FA'))
        self.assertIn('tempToken', data)
        self.assertIn('devOtp', data)

        temp_token = data['tempToken']
        otp_code = data['devOtp']

        # Step 2: Test Resend 2FA code
        res_resend = self.client.post('/api/auth/resend-2fa', json={"tempToken": temp_token})
        self.assertEqual(res_resend.status_code, 200)
        resend_data = res_resend.get_json()
        self.assertTrue(resend_data.get('success'))
        fresh_otp = resend_data.get('devOtp')

        # Step 3: Verify 2FA with the fresh code
        verify_res = self.client.post('/api/auth/verify-2fa', json={
            "tempToken": temp_token,
            "otp": fresh_otp
        })
        self.assertEqual(verify_res.status_code, 200)
        verify_data = verify_res.get_json()
        self.assertTrue(verify_data.get('success'))
        self.assertIn('token', verify_data)
        self.assertTrue(verify_data['user']['isAdmin'])

    def test_rider_profile(self):
        res = self.client.get('/api/rider/profile?riderId=RDR-801')
        self.assertEqual(res.status_code, 200)
        data = res.get_json()
        self.assertTrue(data.get('success'))
        self.assertEqual(data['rider']['name'], 'Samson Kimani')

    def test_stats_dashboard(self):
        res = self.client.get('/api/stats/dashboard')
        self.assertEqual(res.status_code, 200)
        data = res.get_json()
        self.assertTrue(data.get('success'))
    def test_contact_submission(self):
        payload = {
            "name": "Jane Doe",
            "email": "jane@example.com",
            "phone": "0798765432",
            "topic": "repair",
            "subject": "Screen Replacement Inquiry",
            "message": "Do you repair Lenovo ThinkPad displays?"
        }
        res = self.client.post('/api/contact', json=payload)
        self.assertEqual(res.status_code, 201)
        data = res.get_json()
        self.assertTrue(data.get('success'))
        self.assertIn('inquiry', data)

    def test_google_oauth(self):
        payload = {
            "profile": {
                "email": "google_test_user@gmail.com",
                "name": "Google Test Customer",
                "sub": "goog_sub_987654321",
                "picture": "https://example.com/avatar.jpg"
            }
        }
        res = self.client.post('/api/auth/oauth/google', json=payload)
        self.assertEqual(res.status_code, 200)
        data = res.get_json()
        self.assertTrue(data.get('success'))
        self.assertIn('token', data)
        self.assertEqual(data['user']['email'], 'google_test_user@gmail.com')
        self.assertEqual(data['user']['oauthProvider'], 'google')

    def test_facebook_oauth(self):
        payload = {
            "profile": {
                "email": "fb_test_user@facebook.com",
                "name": "Facebook Test Customer",
                "id": "fb_id_123456789",
                "picture": "https://example.com/fb_avatar.jpg"
            }
        }
        res = self.client.post('/api/auth/oauth/facebook', json=payload)
        self.assertEqual(res.status_code, 200)
        data = res.get_json()
        self.assertTrue(data.get('success'))
        self.assertIn('token', data)
        self.assertEqual(data['user']['email'], 'fb_test_user@facebook.com')
        self.assertEqual(data['user']['oauthProvider'], 'facebook')

    def test_mpesa_stk_flow(self):
        # 1. Trigger STK push
        payload = {
            "phone": "0712345678",
            "amount": 100,
            "orderId": "TEST-ORD-101"
        }
        res = self.client.post('/api/payments/stk-push', json=payload)
        self.assertEqual(res.status_code, 200)
        data = res.get_json()
        self.assertTrue(data.get('success'))
        self.assertIn('checkoutRequestId', data)
        chk_id = data['checkoutRequestId']

        # 2. Check pending status
        status_res = self.client.get(f'/api/payments/status/{chk_id}')
        self.assertEqual(status_res.status_code, 200)

        # 3. Simulate customer PIN success
        sim_res = self.client.post('/api/payments/simulate-stk', json={
            "checkoutRequestId": chk_id,
            "status": "SUCCESS"
        })
        self.assertEqual(sim_res.status_code, 200)
        sim_data = sim_res.get_json()
        self.assertEqual(sim_data.get('status'), 'SUCCESS')

        # 4. Verify transaction marked as paid
        final_status = self.client.get(f'/api/payments/status/{chk_id}')
        self.assertEqual(final_status.status_code, 200)
        self.assertTrue(final_status.get_json().get('isPaid'))

if __name__ == '__main__':
    unittest.main()
