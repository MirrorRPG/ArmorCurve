import socket, struct, sys, time

HOST, PORT, PASSWORD = "127.0.0.1", 25575, "armorcurvetest"


def send(sock, req_id, ptype, body):
    payload = struct.pack("<ii", req_id, ptype) + body.encode("utf8") + b"\x00\x00"
    sock.sendall(struct.pack("<i", len(payload)) + payload)
    length = struct.unpack("<i", recv_exact(sock, 4))[0]
    data = recv_exact(sock, length)
    rid, rtype = struct.unpack("<ii", data[:8])
    return rtype, data[8:].rstrip(b"\x00").decode("utf8", "replace")


def recv_exact(sock, n):
    buf = b""
    while len(buf) < n:
        chunk = sock.recv(n - len(buf))
        if not chunk:
            raise ConnectionError("closed")
        buf += chunk
    return buf


sock = socket.create_connection((HOST, PORT), timeout=10)
rtype, _ = send(sock, 1, 3, PASSWORD)
if rtype == -1:
    print("AUTH FAILED")
    sys.exit(1)
print("auth ok")

for command in sys.argv[1:]:
    rtype, body = send(sock, 2, 2, command)
    print(f"> {command}\n  {body}")

sock.close()
