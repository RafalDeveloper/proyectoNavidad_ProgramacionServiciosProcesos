import kotlin.system.exitProcess

val lemas = mapOf(
    "Stark" to "Winter is Coming",
    "Lannister" to "Hear Me Roar",
    "Targaryen" to "Fire and Blood",
    "Baratheon" to "Ours is the Fury",
    "Greyjoy" to "We Do Not Sow"
)

// Tarea 1: a partir de "CASA nombre" devuelve la respuesta
fun resolverCasa(linea: String): String {
    val partes = linea.trim().split(Regex("\\s+"))
    if (partes.size != 2 || partes[0] != "CASA") {
        return "ERROR formato incorrecto"
    }
    val nombre = partes[1].replaceFirstChar { it.uppercase() }
    val lema = lemas[nombre]
    return if (lema != null) "OK $lema" else "ERROR casa desconocida"
}

// Modo maestre: lee órdenes por la entrada y responde por la salida
fun modoMaestre(id: Int) {
    var correctos = 0
    var errores = 0

    while (true) {
        val linea = readlnOrNull() ?: break
        val orden = linea.trim()

        when {
            orden == "FIN" -> {
                println("STATS $id $correctos $errores")
                System.out.flush()
                exitProcess(0)
            }
            orden == "TRAICION" -> {
                System.err.println("[T$id] El maestre ha sido ejecutado por traición")
                System.err.flush()
                exitProcess(7)
            }
            else -> {
                val respuesta = resolverCasa(orden)
                if (respuesta.startsWith("OK")) correctos++ else errores++
                System.err.println("[T$id] $orden -> $respuesta")
                println(respuesta)
                System.out.flush()
            }
        }
    }
}

fun main(args: Array<String>) {
    if (args.size == 2 && args[0] == "maestre") {
        modoMaestre(args[1].toInt())
    } else {
        System.err.println("Uso: maestre <id> | comandar <fichero> <numMaestres>")
        exitProcess(1)
    }
}
