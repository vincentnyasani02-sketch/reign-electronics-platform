import urllib.request
import json

# 1. Fetch riders list
req = urllib.request.Request('http://127.0.0.1:5000/api/rider/list')
resp = urllib.request.urlopen(req)
riders_data = json.loads(resp.read().decode('utf-8'))
print('Riders count:', riders_data.get('count'))
for r in riders_data.get('riders', []):
    print(f" - {r['name']} ({r['id']}): Online={r['isOnline']}")

# 2. Get an order to assign
req_orders = urllib.request.Request('http://127.0.0.1:5000/api/orders')
resp_orders = urllib.request.urlopen(req_orders)
orders_data = json.loads(resp_orders.read().decode('utf-8'))
order_id = orders_data['orders'][0]['id']
print('Testing with order:', order_id)

# 3. Assign to online rider
assign_payload = {
    'orderId': order_id,
    'riderId': 'RDR-801',
    'deliveryFeePayout': 250.0,
    'returnEmptyCylinder': True,
    'collectCash': True,
    'cashAmountToCollect': 2800.0
}
req_assign = urllib.request.Request(
    'http://127.0.0.1:5000/api/rider/assign',
    data=json.dumps(assign_payload).encode('utf-8'),
    headers={'Content-Type': 'application/json'}
)
resp_assign = urllib.request.urlopen(req_assign)
print('Assign result:', json.loads(resp_assign.read().decode('utf-8'))['message'])

# 4. Turn Daniel Kiprono offline, and verify cannot assign
urllib.request.urlopen(urllib.request.Request(
    'http://127.0.0.1:5000/api/rider/profile?riderId=RDR-805',
    data=json.dumps({'isOnline': False}).encode('utf-8'),
    headers={'Content-Type': 'application/json'},
    method='PUT'
))
print('Turned RDR-805 offline')

try:
    urllib.request.urlopen(urllib.request.Request(
        'http://127.0.0.1:5000/api/rider/assign',
        data=json.dumps({'orderId': order_id, 'riderId': 'RDR-805'}).encode('utf-8'),
        headers={'Content-Type': 'application/json'}
    ))
except urllib.error.HTTPError as e:
    print('Assigning to offline rider rejected with HTTP:', e.code)
    print('Error message:', json.loads(e.read().decode('utf-8'))['error'])
