# Seed URLs de partida

`urls.txt` contiene puntos iniciales candidatos: ESMA Registers y BIS Data Portal.
No son una lista cerrada de dominios: Nutch puede seguir enlaces HTTP/HTTPS hacia
otros hosts para descubrir nuevas fuentes.

El rastreo obedece `robots.txt`, usa un hilo y una pausa de dos segundos entre
peticiones. Cada ejecución está limitada a dos rondas, veinte URLs por ronda y
tres saltos desde las semillas. Añade aquí nuevos catálogos o directorios
institucionales cuando quieras ampliar los puntos de partida.
