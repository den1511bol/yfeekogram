# Пример плагина Yfeekogram. Разработчик: @yfeeeee
# Установка: Настройки → Дополнительные настройки клиента → «Установить плагин из файла .py».
# Команды пишутся в любом чате с точки: .hello мир   .shout текст
from yfee_host import Plugin


class Hello(Plugin):
    name = "Привет"
    version = "1.0"

    def on_load(self):
        self.command("hello", self.hello)
        self.command("shout", self.shout)

    def hello(self, args, chat_id):
        self.toast("Привет, " + (args or "мир") + "!")

    def shout(self, args, chat_id):
        self.send(chat_id, (args or "").upper() + "!")

    # Меняем исходящий текст: убираем двойные пробелы. Вернуть None — оставить как есть.
    def on_outgoing(self, chat_id, text):
        if "  " in text:
            return " ".join(text.split())
        return None


PLUGIN = Hello
