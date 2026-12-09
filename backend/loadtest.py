"""500 抢 200 并发压测（放 backend/ 下，避免 mvn clean 删除）"""
import json, urllib.request, urllib.error, random, socket, time
from concurrent.futures import ThreadPoolExecutor

BASE = 'http://localhost:8080'
TOTAL = 500
CONCURRENCY = 100
STOCK = 200
SESSION_ID = 2001
CATEGORY_ID = 3005

def req(method, url, body=None, token=None, timeout=20):
    data = json.dumps(body).encode() if body is not None else None
    h = {'Content-Type': 'application/json'}
    if token:
        h['Authorization'] = token
    r = urllib.request.Request(BASE + url, data=data, headers=h, method=method)
    try:
        with urllib.request.urlopen(r, timeout=timeout) as resp:
            return resp.status, json.loads(resp.read().decode())
    except urllib.error.HTTPError as e:
        try:
            return e.code, json.loads(e.read().decode())
        except Exception:
            return e.code, {'raw': 'err'}
    except Exception as e:
        return 0, {'err': str(e)[:80]}

def gen_id_card():
    b = '110101' + '19900101' + f'{random.randint(0, 999):03d}'
    w = [7, 9, 10, 5, 8, 4, 2, 1, 6, 3, 7, 9, 10, 5, 8, 4, 2]
    c = '10X98765432'
    return b + c[sum(int(b[i]) * w[i] for i in range(17)) % 11]

class R:
    def __init__(self):
        self.s = socket.create_connection(('127.0.0.1', 6379), timeout=5)
        self.s.sendall(b'*2\r\n$4\r\nAUTH\r\n$10\r\nChen061116\r\n')
        self.s.recv(1024)

    def cmd(self, *args):
        p = f'*{len(args)}\r\n' + ''.join(
            f'${len(str(a).encode())}\r\n{a}\r\n' for a in args)
        self.s.sendall(p.encode())
        return self.s.recv(65535).decode(errors='ignore').strip()

def main():
    r = R()
    # 1. 重置库存（Redis 200 张 + 清限购/证件）
    r.cmd('HSET', 'cloudticket:stock:real:2001', str(CATEGORY_ID), str(STOCK))
    r.cmd('DEL', 'cloudticket:limit:2001')
    r.cmd('DEL', 'cloudticket:idcard:2001')
    print(f'=== 1. 重置库存：公开池 {STOCK} 张，清 limit/idcard ===')

    # 2. 准备用户
    print(f'=== 2. 准备 {TOTAL} 个用户（各 1 观演人）===')
    users = []
    t0 = time.time()
    for i in range(TOTAL):
        phone = '139' + str(random.randint(10000000, 99999999))
        st, d = req('POST', '/user/auth/register', {'phone': phone, 'password': 'test123456'})
        if d.get('code') != 1:
            continue
        token = d['data']['token']
        st, d = req('POST', '/user/attendee', {'name': f'压测{i}', 'idCardNo': gen_id_card()}, token)
        if d.get('code') != 1:
            continue
        users.append((token, int(d['data']['id'])))
        if (i + 1) % 100 == 0:
            print(f'   已准备 {i + 1}')
    print(f'   准备完成 {len(users)} 人，耗时 {time.time() - t0:.1f}s')

    # 3. 并发下单
    print(f'=== 3. 并发下单（{CONCURRENCY} 并发，共 {len(users)} 单）===')
    latencies = []
    results = []

    def one(item):
        token, aid = item
        body = {'sessionId': SESSION_ID, 'items': [{'categoryId': CATEGORY_ID, 'attendeeIds': [aid]}]}
        s = time.time()
        st, d = req('POST', '/user/orders', body, token, timeout=30)
        e = time.time() - s
        latencies.append(e * 1000)
        results.append((d.get('code'), d.get('msg')))

    t0 = time.time()
    with ThreadPoolExecutor(max_workers=CONCURRENCY) as ex:
        list(ex.map(one, users))
    total_time = time.time() - t0

    ok = sum(1 for c, m in results if c == 1)
    latencies.sort()
    n = len(latencies)

    def pct(p):
        return latencies[min(int(n * p / 100), n - 1)]

    print(f'   总耗时 {total_time:.2f}s  TPS {n / total_time:.1f}')
    print(f'   成功 {ok} / 失败 {n - ok}')
    print(f'   延迟 P50 {pct(50):.0f}ms  P95 {pct(95):.0f}ms  P99 {pct(99):.0f}ms  MAX {latencies[-1]:.0f}ms')

    # 4. 等消费者落库
    print('=== 4. 等消费者落库（8s）===')
    time.sleep(8)
    left = r.cmd('HGET', 'cloudticket:stock:real:2001', str(CATEGORY_ID)).split('\r\n')[-1]
    print(f'   Redis 剩余库存 = {left} （应 = {STOCK} - 成功数 = {STOCK - ok}）')
    print('   ✅ 不超卖' if left == str(STOCK - ok) else '   ❌ 库存不一致')

if __name__ == '__main__':
    main()
