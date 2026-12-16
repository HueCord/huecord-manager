package app.huecord.manager.utils

inline fun <reified E : Enum<E>> enumOrDefault(name: String?, defaultValue: E): E =
    enumValues<E>().firstOrNull { it.name == name } ?: defaultValue
