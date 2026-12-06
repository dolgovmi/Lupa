package com.example.lupa.core.error

enum class ErrorCode(val defaultMessage: String) {
    E_VAL("Некорректные входные данные"),
    E_FILE("Не удалось открыть книгу. Поддерживаются файлы EPUB без защиты"),
    E_MODEL("Нужно загрузить язык. Подключитесь к интернету и повторите"),
    E_TRANS("Не удалось перевести. Попробуйте ещё раз"),
    E_LIMIT("В бесплатной версии — до 3 книг и 50 слов"),
    E_DUP("Слово уже в списке"),
    E_NOTFOUND("Не найдено. Обновите список"),
    E_DB("Не удалось сохранить. Попробуйте ещё раз")
}

class AppError(
    val code: ErrorCode,
    message: String = code.defaultMessage,
    cause: Throwable? = null
) : Exception(message, cause)
