# Хост Python-плагинов Yfeekogram. Разработчик: @yfeeeee
#
# Минимальный API плагина:
#
#   from yfee_host import Plugin
#
#   class MyPlugin(Plugin):
#       name = "Мой плагин"
#       version = "1.0"
#       def on_load(self):
#           self.command("hello", self.hello)           # отправь в чате: .hello мир
#       def hello(self, args, chat_id):
#           self.toast("Привет, " + args)
#       def on_outgoing(self, chat_id, text):           # вернуть новый текст, None — не менять, "" — не отправлять
#           return None
#       def on_incoming(self, chat_id, from_id, text):
#           pass
#
#   PLUGIN = MyPlugin
#
# Методы: self.toast(текст), self.send(chat_id, текст), self.my_id(), self.log(текст)
import importlib.util
import os
import traceback

PLUGINS = {}   # file -> экземпляр
ERRORS = {}    # file -> текст ошибки
COMMANDS = {}  # имя команды -> (плагин, функция)


def _bridge():
    from java import jclass
    return jclass("org.telegram.messenger.YfeePyBridge")


class Plugin:
    name = ""
    version = "1.0"

    def __init__(self, file):
        self._file = file

    def on_load(self):
        pass

    def on_unload(self):
        pass

    def on_outgoing(self, chat_id, text):
        return None

    def on_incoming(self, chat_id, from_id, text):
        pass

    def command(self, name, fn):
        COMMANDS[name.lower().lstrip(".")] = (self, fn)

    def toast(self, text):
        _bridge().toast(str(text))

    def send(self, chat_id, text):
        _bridge().send(int(chat_id), str(text))

    def my_id(self):
        return int(_bridge().myId())

    def log(self, text):
        _bridge().log(str(text))


def load(path):
    """Загружает один файл плагина. Возвращает "" или текст ошибки."""
    unload(path)
    try:
        spec = importlib.util.spec_from_file_location("yfeeplugin_" + os.path.basename(path)[:-3], path)
        mod = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(mod)
        cls = getattr(mod, "PLUGIN", None)
        if cls is None:
            raise RuntimeError("в файле нет PLUGIN = КлассПлагина")
        inst = cls(path)
        PLUGINS[path] = inst
        ERRORS.pop(path, None)
        inst.on_load()
        return ""
    except BaseException:
        PLUGINS.pop(path, None)
        err = traceback.format_exc()
        ERRORS[path] = err
        return err[-600:]


def unload(path):
    inst = PLUGINS.pop(path, None)
    if inst is not None:
        for k in [k for k, v in COMMANDS.items() if v[0] is inst]:
            COMMANDS.pop(k, None)
        try:
            inst.on_unload()
        except BaseException:
            pass


def info(path):
    inst = PLUGINS.get(path)
    if inst is not None:
        return (getattr(inst, "name", "") or os.path.basename(path)) + "|" + str(getattr(inst, "version", ""))
    return ""


def error(path):
    return ERRORS.get(path, "")


def outgoing(chat_id, text):
    """Возвращает None — не менять; иначе итоговый текст ("" — не отправлять)."""
    result = None
    cur = text
    if len(cur) > 1 and cur[0] == ".":
        parts = cur[1:].split(" ", 1)
        entry = COMMANDS.get(parts[0].lower())
        if entry is not None:
            try:
                entry[1](parts[1] if len(parts) > 1 else "", chat_id)
            except BaseException:
                _bridge().log(traceback.format_exc()[-400:])
            return ""
    for inst in list(PLUGINS.values()):
        try:
            r = inst.on_outgoing(chat_id, cur)
            if r is not None:
                cur = r
                result = r
        except BaseException:
            _bridge().log(traceback.format_exc()[-400:])
    return result


def incoming(chat_id, from_id, text):
    for inst in list(PLUGINS.values()):
        try:
            inst.on_incoming(chat_id, from_id, text)
        except BaseException:
            _bridge().log(traceback.format_exc()[-400:])
