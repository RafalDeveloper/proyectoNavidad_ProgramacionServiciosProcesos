# El Muro: Sistema de Cuervos Mensajeros

Proyecto de Programación de servicios y procesos (2.º DAM).
Autor: Rafal Wozniak Bebenek

El programa tiene dos modos. El comandante lanza varios maestres
hijos y les reparte órdenes. Cada maestre responde con el lema
de la casa que se le pide.

## Compilar

    kotlinc src/Main.kt -include-runtime -d elmuro.jar

## Ejecutar

Modo comandante, con el fichero de órdenes y el número de maestres:

    java -jar elmuro.jar comandar pruebas/ordenes.txt 3

Modo maestre suelto, para probarlo a mano:

    java -jar elmuro.jar maestre 1

En este modo se escriben las órdenes por teclado, por ejemplo
"CASA Stark", y se termina con "FIN".

## Cómo funciona

Las órdenes se reparten por turnos: la primera al maestre 1, la
segunda al 2, la tercera al 3 y luego otra vez al 1. Es el reparto
round-robin.

Cada maestre escribe su registro en logs/maestre-<id>.log. Así las
respuestas no se mezclan con los registros.

Si un maestre recibe TRAICION, termina con código 7 y no responde.
El comandante lo detecta porque no llega respuesta, mira el código
de salida y lanza un sustituto con el mismo número. El resto sigue
sin parar.

Al final el comandante envía FIN a cada maestre y espera como
máximo 2 segundos. Si alguno no termina, lo cierra a la fuerza.
Cada maestre devuelve sus estadísticas con STATS.
