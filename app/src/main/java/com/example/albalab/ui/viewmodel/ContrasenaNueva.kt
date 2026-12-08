package com.example.albalab.ui.viewmodel

private val letra = Regex("""\p{L}""")
private val numero = Regex("""\p{Nd}""")

internal fun errorContrasenaNueva(password: String): String? = when {
    password.isBlank() -> "Escribe una contraseña nueva."
    password.length < 8 -> "La contraseña debe tener al menos 8 caracteres."
    password.toByteArray(Charsets.UTF_8).size > 72 ->
        "La contraseña es demasiado larga. Prueba con menos caracteres."
    !letra.containsMatchIn(password) || !numero.containsMatchIn(password) ->
        "La contraseña debe incluir al menos una letra y un número."
    else -> null
}
