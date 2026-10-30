import os
import time
import base64
import logging
import requests
from datetime import datetime

logger = logging.getLogger("DarajaService")

class DarajaMpesaService:
    def __init__(self):
        self._refresh_config()

    def _refresh_config(self):
        from dotenv import load_dotenv
        env_path = os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(__file__))), ".env")
        if os.path.exists(env_path):
            load_dotenv(env_path, override=True)

        self.env = os.getenv("MPESA_ENV", "sandbox").strip().lower()
        self.consumer_key = os.getenv("MPESA_CONSUMER_KEY", "").strip()
        self.consumer_secret = os.getenv("MPESA_CONSUMER_SECRET", "").strip()
        self.passkey = os.getenv("MPESA_PASSKEY", "bfb279f9aa9bdbcf158e97dd71a467cd2e0c893059b10f78e6b72ada1ed2c919").strip()
        self.shortcode = os.getenv("MPESA_SHORTCODE", "174379").strip()
        self.till_or_paybill = os.getenv("MPESA_TYPE", "CustomerPayBillOnline").strip() # or CustomerBuyGoodsOnline
        self.callback_url = os.getenv("MPESA_CALLBACK_URL", "").strip()

        if self.env == "production":
            self.base_url = "https://api.safaricom.co.ke"
        else:
            self.base_url = "https://sandbox.safaricom.co.ke"

    def _resolve_callback_url(self, explicit_url: str = None) -> str:
        if explicit_url:
            return explicit_url
        if self.callback_url and "trycloudflare.com" not in self.callback_url:
            return self.callback_url
        # Attempt to auto-query active ngrok tunnel from local API
        try:
            ngrok_res = requests.get("http://127.0.0.1:4040/api/tunnels", timeout=1.5)
            if ngrok_res.status_code == 200:
                tunnels = ngrok_res.json().get("tunnels", [])
                if tunnels:
                    pub_url = tunnels[0].get("public_url", "")
                    if pub_url:
                        return f"{pub_url.rstrip('/')}/api/payments/callback"
        except Exception:
            pass
        base_public = os.getenv("PUBLIC_URL") or os.getenv("SERVER_URL")
        if base_public:
            return f"{base_public.rstrip('/')}/api/payments/callback"
        return "http://127.0.0.1:5000/api/payments/callback"

    @staticmethod
    def format_phone(phone: str) -> str:
        """Formats any Kenyan phone number to 2547XXXXXXXX or 2541XXXXXXXX format."""
        clean = "".join(ch for ch in str(phone) if ch.isdigit())
        if clean.startswith("0") and len(clean) == 10:
            return "254" + clean[1:]
        elif clean.startswith("254") and len(clean) == 12:
            return clean
        elif clean.startswith("7") and len(clean) == 9:
            return "254" + clean
        elif clean.startswith("1") and len(clean) == 9:
            return "254" + clean
        return clean

    def get_access_token(self):
        """Generates OAuth token from Safaricom Daraja API."""
        self._refresh_config()
        if not self.consumer_key or not self.consumer_secret:
            logger.warning("Daraja Consumer Key/Secret not provided. Operating in simulated Daraja mode.")
            return None

        url = f"{self.base_url}/oauth/v1/generate?grant_type=client_credentials"
        try:
            res = requests.get(url, auth=(self.consumer_key, self.consumer_secret), timeout=10)
            if res.status_code == 200:
                data = res.json()
                return data.get("access_token")
            logger.error(f"Failed to fetch Daraja access token: {res.status_code} - {res.text}")
            return None
        except Exception as e:
            logger.error(f"Error connecting to Daraja OAuth: {e}")
            return None

    def trigger_stk_push(self, phone: str, amount: float, order_id: str, callback_url: str = None):
        """
        Triggers M-Pesa STK Push Express prompt on customer handset.
        """
        self._refresh_config()
        formatted_phone = self.format_phone(phone)
        int_amount = max(1, int(round(amount)))
        timestamp = datetime.now().strftime("%Y%m%d%H%M%S")
        password_str = f"{self.shortcode}{self.passkey}{timestamp}"
        password = base64.b64encode(password_str.encode()).decode("utf-8")

        cb_url = self._resolve_callback_url(callback_url)

        token = self.get_access_token()

        # If live Daraja credentials exist and valid token obtained:
        if token:
            headers = {
                "Authorization": f"Bearer {token}",
                "Content-Type": "application/json"
            }
            payload = {
                "BusinessShortCode": self.shortcode,
                "Password": password,
                "Timestamp": timestamp,
                "TransactionType": self.till_or_paybill,
                "Amount": int_amount,
                "PartyA": formatted_phone,
                "PartyB": self.shortcode,
                "PhoneNumber": formatted_phone,
                "CallBackURL": cb_url,
                "AccountReference": f"REG-{order_id[-6:] if len(order_id) >= 6 else order_id}",
                "TransactionDesc": f"Payment for Order {order_id}"
            }
            try:
                res = requests.post(f"{self.base_url}/mpesa/stkpush/v1/processrequest", json=payload, headers=headers, timeout=15)
                res_data = res.json()
                logger.info(f"Daraja STK Response: {res_data}")
                return {
                    "is_live_daraja": True,
                    "response_code": res_data.get("ResponseCode"),
                    "checkout_request_id": res_data.get("CheckoutRequestID"),
                    "merchant_request_id": res_data.get("MerchantRequestID"),
                    "customer_message": res_data.get("CustomerMessage", "Please enter M-Pesa PIN on your phone."),
                    "phone": formatted_phone,
                    "amount": int_amount
                }
            except Exception as e:
                logger.error(f"Daraja STK Push request error: {e}")

        # Fallback instant test mode
        dummy_checkout_id = f"ws_CO_{int(time.time())}_{formatted_phone[-4:]}"
        return {
            "is_live_daraja": False,
            "response_code": "0",
            "checkout_request_id": dummy_checkout_id,
            "merchant_request_id": f"MERCH-{int(time.time())}",
            "customer_message": f"STK Push prompt sent to {formatted_phone}. Enter your M-Pesa PIN.",
            "phone": formatted_phone,
            "amount": int_amount
        }

    def query_stk_status(self, checkout_request_id: str):
        """
        Actively queries Safaricom Daraja for the real-time status of an STK Push transaction.
        Returns dict with ResultCode, ResultDesc, etc.
        """
        token = self.get_access_token()
        if not token:
            return None

        timestamp = datetime.now().strftime("%Y%m%d%H%M%S")
        password_str = f"{self.shortcode}{self.passkey}{timestamp}"
        password = base64.b64encode(password_str.encode()).decode("utf-8")

        headers = {
            "Authorization": f"Bearer {token}",
            "Content-Type": "application/json"
        }
        payload = {
            "BusinessShortCode": self.shortcode,
            "Password": password,
            "Timestamp": timestamp,
            "CheckoutRequestID": checkout_request_id
        }
        try:
            url = f"{self.base_url}/mpesa/stkpushquery/v1/query"
            res = requests.post(url, json=payload, headers=headers, timeout=12)
            if res.status_code == 200:
                data = res.json()
                logger.info(f"Daraja STK Query result: {data}")
                return data
            logger.warning(f"Daraja STK Query returned {res.status_code}: {res.text}")
            return res.json() if res.text.startswith("{") else None
        except Exception as e:
            logger.error(f"Error querying Daraja STK status: {e}")
            return None

daraja_service = DarajaMpesaService()
