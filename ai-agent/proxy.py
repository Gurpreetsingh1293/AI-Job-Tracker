from http.server import HTTPServer, BaseHTTPRequestHandler

class RequestHandler(BaseHTTPRequestHandler):
    def do_POST(self):
        content_length = int(self.headers.get('Content-Length', 0))
        body = self.rfile.read(content_length)
        print("============= INCOMING POST REQUEST =============")
        print("HEADERS:")
        for k, v in self.headers.items():
            print(f"{k}: {v}")
        print("BODY:", body.decode('utf-8'))
        print("=================================================")
        
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        self.wfile.write(b'{"success":true,"message":"OK","analysis":{"recommended_action":"Pass"},"error":null}')

if __name__ == '__main__':
    print("Starting proxy on port 8002...")
    HTTPServer(('127.0.0.1', 8002), RequestHandler).serve_forever()
