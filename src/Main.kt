import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.concurrent.TimeUnit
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

// Un maestre en marcha, con sus canales para hablar con él
class Maestre(
    val id: Int,
    val proceso: Process,
    val entrada: BufferedWriter,
    val salida: BufferedReader
)

// Ruta del jar que se está ejecutando, para lanzar los hijos igual
fun rutaJar(): String {
    val ruta = File(object {}.javaClass.protectionDomain.codeSource.location.toURI())
    return if (ruta.name.endsWith(".jar")) ruta.absolutePath else "elmuro.jar"
}

// Tarea 2: lanza un proceso hijo en modo maestre
fun lanzarMaestre(id: Int): Maestre {
    val carpetaLogs = File("logs")
    if (!carpetaLogs.exists()) carpetaLogs.mkdirs()

    // Uso el mismo java que está ejecutando este programa
    val java = File(System.getProperty("java.home"), "bin/java").absolutePath
    val constructor = ProcessBuilder(java, "-jar", rutaJar(), "maestre", id.toString())
    constructor.redirectError(ProcessBuilder.Redirect.appendTo(File(carpetaLogs, "maestre-$id.log")))

    val proceso = constructor.start()
    val entrada = BufferedWriter(OutputStreamWriter(proceso.outputStream))
    val salida = BufferedReader(InputStreamReader(proceso.inputStream))
    return Maestre(id, proceso, entrada, salida)
}

// Tarea 3: envía una orden y espera la respuesta
fun enviar(maestre: Maestre, mensaje: String): String? {
    return try {
        maestre.entrada.write(mensaje)
        maestre.entrada.newLine()
        maestre.entrada.flush()
        maestre.salida.readLine()
    } catch (e: IOException) {
        null
    }
}

// Tarea 5: cierra un maestre con FIN esperando como máximo 2 segundos.
// Si no responde con sus estadísticas, devuelvo "STATS id sin datos".
fun cerrar(maestre: Maestre): String {
    val stats = enviar(maestre, "FIN")
    if (!maestre.proceso.waitFor(2, TimeUnit.SECONDS)) {
        maestre.proceso.destroyForcibly()
        maestre.proceso.waitFor()
    }
    return stats ?: "STATS ${maestre.id} sin datos"
}

// Modo comandar: reparte las órdenes del fichero entre los maestres
fun modoComandar(fichero: String, numMaestres: Int) {
    if (numMaestres < 1) {
        System.err.println("El número de maestres tiene que ser 1 o más")
        exitProcess(1)
    }
    if (!File(fichero).exists()) {
        System.err.println("No existe el fichero $fichero")
        exitProcess(1)
    }

    val ordenes = File(fichero).readLines().map { it.trim() }.filter { it.isNotEmpty() }
    val maestres = MutableList(numMaestres) { lanzarMaestre(it + 1) }
    println("Lanzados $numMaestres maestres")

    var caidos = 0
    var turno = 0

    for (orden in ordenes) {
        val posicion = turno % numMaestres
        turno++
        var maestre = maestres[posicion]
        var respuesta = enviar(maestre, orden)

        if (respuesta == null) {
            // El maestre ha caído: miro su código y lanzo un sustituto
            maestre.proceso.waitFor()
            val codigo = maestre.proceso.exitValue()
            caidos++
            val sustituto = lanzarMaestre(maestre.id)
            maestres[posicion] = sustituto
            println("[T${maestre.id}] $orden -> maestre caído (código $codigo), relanzado PID ${sustituto.proceso.pid()}")

            // Si no era una traición, repito la orden con el sustituto
            if (orden != "TRAICION") {
                maestre = sustituto
                respuesta = enviar(maestre, orden)
                if (respuesta != null) println("[T${maestre.id}] $orden -> $respuesta")
            }
        } else {
            println("[T${maestre.id}] $orden -> $respuesta")
        }
    }

    println("Resumen:")
    for (maestre in maestres) {
        val stats = cerrar(maestre)
        println("$stats (codigo ${maestre.proceso.exitValue()})")
    }
    println("Órdenes leídas: ${ordenes.size}")
    println("Maestres caídos: $caidos")
}

fun main(args: Array<String>) {
    when {
        args.size == 2 && args[0] == "maestre" -> modoMaestre(args[1].toInt())
        args.size == 3 && args[0] == "comandar" -> modoComandar(args[1], args[2].toInt())
        else -> {
            System.err.println("Uso: maestre <id> | comandar <fichero> <numMaestres>")
            exitProcess(1)
        }
    }
}