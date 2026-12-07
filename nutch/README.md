# Semillas de rastreo

`urls.txt` mantiene dos semillas de partida del prototipo (ESMA Registers y BIS
Data Portal) y añade puntos oficiales de noticias y publicaciones económicas:
Federal Reserve, European Central Bank, U.S. Bureau of Labor Statistics, Bank of
England, Eurostat, World Bank y OECD. Son puntos de partida, no una lista
cerrada ni fuentes aprobadas para invertir.

El rastreo obedece `robots.txt`, usa un hilo y una pausa mínima de cinco segundos
entre peticiones. Cada ejecución está limitada a dos rondas, hasta 50 URLs por ronda y tres saltos desde las semillas. La cobertura real depende de los enlaces
publicados, el marcado de cada web y el parser HTML de Nutch; las páginas que
requieren JavaScript pueden no aportar enlaces al rastreador.

Añade nuevas semillas solo después de comprobar que la URL sirve contenido útil
y que las reglas de rastreo y condiciones del sitio permiten este uso. Se omitió
IMF News porque los términos del IMF prohíben descargas masivas automatizadas sin
permiso explícito.
