# Compilador - Proyecto Final

**Universidad Politécnica de Chiapas**  
**Asignatura:** Compiladores e Intérpretes  
**Proyecto:** Compilador de Lenguaje Personalizado en Español

---

## Descripción

Compilador completo de 7 fases que traduce código fuente en español a código ejecutable en máquina virtual. Implementa todas las etapas clásicas de un compilador: análisis léxico, sintáctico, semántico, generación de código intermedio, optimización, generación de código objeto y ejecución.

---

## Características del Lenguaje

### Palabras Reservadas (15):
`programa` `entero` `decimal` `texto` `constante` `si` `sino` `mientras` `hacer` `para` `segun` `caso` `defecto` `romper` `imprimir`

### Tipos de Datos:
- **entero**: Números sin decimales
- **decimal**: Números con decimales  
- **texto**: Cadenas de caracteres

### Estructuras de Control:
- `si/sino` - Condicional if-else
- `mientras` - While loop
- `hacer-mientras` - Do-while loop
- `para` - For loop with init; condition; update
- `segun/caso/defecto` - Switch-case con break y default

### Operadores:
- **Aritméticos:** `+` `-` `*` `/` `%`
- **Relacionales:** `<` `>` `==` `!=` `<=` `>=`
- **Lógicos:** `&&` `||` `!`

---

## Estructura del Proyecto

```
ProyectoFinal/
├── src/compilador/
│   ├── Main.java              # Punto de entrada
│   ├── Lexer.java             # Análisis léxico (152 tokens)
│   ├── Token.java             # Definición de tokens
│   ├── TokenType.java         # Enumeración de tipos de token
│   ├── Parser.java            # Análisis sintáctico
│   ├── AstPrinter.java        # Visualización del árbol
│   ├── Ast.java               # Clases AST
│   ├── SemanticAnalyzer.java  # Análisis semántico
│   ├── IR.java                # Representación intermedia
│   ├── IRGenerator.java       # Generador de código intermedio
│   ├── Optimizer.java         # Optimizador de código
│   ├── ObjectCode.java        # Generador de código objeto
│   ├── MaquinaVirtual.java    # Máquina virtual para ejecución
│   ├── SymbolTablePrinter.java # Impresora de tabla de símbolos
│   └── CompilerException.java # Excepciones del compilador
├── out/                       # Bytecode compilado
├── programa_fuente_final.txt  # Programa de prueba
└── README.md                  # Este archivo
```

---

## Compilación (CMD)

```cmd
cd d:\UNIVERSIDAD\COMPILADORES\ProyectoFinal
javac -d out src\compilador\*.java
```

---

## Ejecución (CMD)

**Para ver salida en consola Y guardar en archivo:**

```cmd
java -cp out compilador.Main programa_fuente_final.txt > SALIDA_COMPLETA.txt 2>&1
type SALIDA_COMPLETA.txt
```

**Solo ver en consola:**

```cmd
java -cp out compilador.Main programa_fuente_final.txt
```

---

## Fases del Compilador

### 1. Análisis Léxico (Lexer)
- Reconoce 152 tipos de tokens
- Identifica palabras reservadas, operadores, literales, identificadores
- Reporta posición de cada token (línea:columna)

### 2. Análisis Sintáctico (Parser)
- Construye árbol sintáctico (AST)
- Validación de reglas gramaticales
- Uso de parser descendente recursivo

### 3. Análisis Semántico
- Validación de tipos de datos
- Verificación de declaración de variables
- Tabla de símbolos con 5 identificadores

### 4. Generación de Código Intermedio
- 57 instrucciones de tres direcciones (3AC)
- Formato independiente de máquina

### 5. Optimización
- Constant folding
- Copy propagation
- Dead code elimination

### 6. Generación de Código Objeto
- 104 instrucciones de máquina virtual
- Stack-based execution model

### 7. Ejecución
- Máquina virtual ejecuta el código objeto
- Salida de resultados

---

## Ejemplo de Uso

### Programa Fuente (`programa_fuente_final.txt`):
```
programa proyectoFinal {
    entero a = 5;
    decimal b = 2.5;
    texto saludo = "Proyecto final compiladores";
    constante entero c = 10;

    a = a + c * 2;
    imprimir(a);
    imprimir(saludo);

    si (a > 10) {
        imprimir("Mayor que 10");
    } sino {
        imprimir("Menor o igual a 10");
    }

    mientras (a > 0) {
        a = a - 3;
    }

    hacer {
        a = a + 1;
    } mientras (a < 3);

    para (entero i = 0; i < 3; i = i + 1) {
        imprimir(i);
    }

    segun (a) {
        caso 0:
            imprimir("cero");
            romper;
        caso 1:
            imprimir("uno");
            romper;
        defecto:
            imprimir("otro valor");
    }
}
```

### Salida del Programa:
```
25
Proyecto final compiladores
Mayor que 10
0
1
2
otro valor
```

---

## Estadísticas

| Métrica | Valor |
|---------|-------|
| Tokens reconocidos | 152 |
| Instrucciones IR | 57 |
| Instrucciones VM | 104 |
| Líneas de código fuente | 39 |
| Líneas de salida | 7 |
| Identificadores | 5 |
| Palabras reservadas | 15 |

---

## Archivos de Salida

Durante la ejecución se genera:

- `SALIDA_COMPLETA.txt` - Contiene todas las fases del compilador

**Para extraer secciones individuales en CMD:**

```cmd
REM Ver solo tokens léxicos
type SALIDA_COMPLETA.txt | findstr /a:0a "PROGRAMA IDENTIFICADOR ENTERO"

REM Guardar solo ejecutables
type SALIDA_COMPLETA.txt | findstr "=== EJECUCION ===" > EJECUCION.txt
```

---

## Validaciones Implementadas

✓ Comprobación de tipos de datos  
✓ Verificación de variables declaradas  
✓ Compatibilidad de operaciones  
✓ Alcance de identificadores  
✓ Detección y reporte de errores  

---

## Tecnologías

- **Lenguaje:** Java 11+
- **Paradigma:** Compiladores clásicos (7 fases)
- **Modelo de ejecución:** Stack-based virtual machine
- **Análisis sintáctico:** Recursive descent parser

---

## Autor

Proyecto Final - Compiladores e Intérpretes  
Universidad Politécnica de Chiapas

---
