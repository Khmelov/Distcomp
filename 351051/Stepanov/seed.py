"""Create the first writer on an empty local server before running the trainer."""
import json
import secrets
from urllib.request import Request, urlopen

url = 'http://127.0.0.1:24110/api/v1.0/writers'
login = input('Email из СЭО: ').strip()
if not 2 <= len(login) <= 64 or '@' not in login:
    raise SystemExit('Проверьте адрес')
with urlopen(url, timeout=5) as response:
    writers = json.load(response)
if not writers:
    data = dict(login=login, firstname='Денис', lastname='Степанов', password=secrets.token_hex(12))
    with urlopen(Request(url, json.dumps(data).encode(), {'Content-Type': 'application/json'}), timeout=5) as response:
        if response.status != 201:
            raise SystemExit('Не удалось создать автора')
with urlopen(url+'/1', timeout=5) as response:
    writer = json.load(response)
if (writer['login'], writer['firstname'], writer['lastname']) != (login, 'Денис', 'Степанов'):
    raise SystemExit('Первая запись принадлежит другому автору. Проверьте подключение к учебной базе.')
print('Writer с id=1 проверен')
