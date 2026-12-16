// BLOCO BRASIL — Mundo Aberto Brasileiro, por IIBERTOX
// Servidor simples: entrega o jogo (index.html). O online e a voz por
// aproximação funcionam ponto a ponto (WebRTC/PeerJS) entre os aparelhos.
const http = require('http');
const fs = require('fs');
const path = require('path');

const PORT = process.env.PORT || 3000;
const file = path.join(__dirname, 'index.html');

const server = http.createServer((req, res) => {
  if (req.url === '/saude' || req.url === '/health') {
    res.writeHead(200, { 'Content-Type': 'text/plain; charset=utf-8' });
    res.end('BLOCO BRASIL online');
    return;
  }
  fs.readFile(file, (err, data) => {
    if (err) {
      res.writeHead(500, { 'Content-Type': 'text/plain; charset=utf-8' });
      res.end('Erro ao carregar o jogo');
      return;
    }
    res.writeHead(200, {
      'Content-Type': 'text/html; charset=utf-8',
      'Cache-Control': 'no-cache',
    });
    res.end(data);
  });
});

server.listen(PORT, () => {
  console.log('BLOCO BRASIL rodando na porta ' + PORT);
});
