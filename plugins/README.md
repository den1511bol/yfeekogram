# Плагины Yfeekogram (Python)
Разработчик: @yfeeeee

Файл `.yplug` (или `.py`) — в чате у него значок угловатого корабля, нажми на файл — установка. Внутри класс на основе `yfee_host.Plugin` и строка `PLUGIN = Класс`. Пример: `hello.py`.

Хуки: `on_load`, `on_unload`, `on_outgoing(chat_id, text)` (вернуть новый текст, `None` — не менять, `""` — не отправлять),
`on_incoming(chat_id, from_id, text)`. Команды: `self.command("имя", fn)` — вызывается, если написать в чате `.имя аргументы`.
Методы: `self.toast(текст)`, `self.send(chat_id, текст)`, `self.my_id()`, `self.log(текст)`.
Плагины выполняются с доступом приложения — ставь только те, которым доверяешь. Совместимости с API exteraGram нет.
