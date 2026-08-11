/* Copyright (C) 2026, Antony L Hosking <hosking@acm.org>
 * All rights reserved.  */

lexer grammar MojoLexer;

@header {
package mojo;
}

// COMMENTS
// TODO
COMMENT : '(' '*' (COMMENT | .)*? '*' ')' -> skip ;
LINE_COMMENT : '//' ~[\r\n]* -> skip ;
// WHITE SPACE
WS : [ \t\n\r\f\b\u000b]+ -> skip ;

// KEYWORDS
BREAK  : 'break'  ;
BY     : 'by'     ;
CONST  : 'const'  ;
DO     : 'do'     ;
ELSE   : 'else'   ;
ENUM   : 'enum'   ;
FOR    : 'for'    ;
IF     : 'if'     ;
LOOP   : 'loop'   ;
OBJECT : 'object' ;
OF     : 'of'     ;
PROC   : 'proc'   ;
RETURN : 'return' ;
STRUCT : 'struct' ;
THEN   : 'then'   ;
TO     : 'to'     ;
TYPE   : 'type'   ;
UNTIL  : 'until'  ;
VAL    : 'val'    ;
VAR    : 'var'    ;
WHILE  : 'while'  ;
WITH   : 'with'   ;

// OPERATORS
EQ     : '='      ;
GT     : '>'      ;
LT     : '<'      ;
NOT    : '!'      ;
COLON  : ':'      ;
SEMI   : ';'      ;
COMMA  : ','      ;
DOT    : '.'      ;
DOTDOT : '..'     ;
ANDAND : '&&'     ;
OROR   : '||'     ;
EQEQ   : '=='     ;
NOTEQ  : '!='     ;
GE     : '>='     ;
LE     : '<='     ;
PLUS   : '+'      ;
MINUS  : '-'      ;
TIMES  : '*'      ;
DIV    : '/'      ;
MOD    : '%'      ;
IN     : 'in'     ;
AND    : '&'      ;
OR     : '|'      ;
XOR    : 'xor'    ;
LSHIFT : '<<'     ;
RSHIFT : '>>'     ;
USHIFT : '>>>'    ;
TILDE  : '~'      ;
PLUSE  : '+='     ;
MINUSE : '-='     ;
TIMESE : '*='     ;
DIVE   : '/='     ;
MODE   : '%='     ;
ANDE   : '&='     ;
ORE    : '|='     ;
XORE   : '^='     ;
LSHE   : '<<='    ;
RSHE   : '>>='    ;
USHE   : '>>>='   ;
CARET  : '^'      ;
LPAREN : '('      ;
RPAREN : ')'      ;
LBRACE : '{'      ;
RBRACE : '}'      ;
LBRACK : '['      ;
RBRACK : ']'      ;

// TODO:
//   ID
//   NUMBER
//   CHAR
//   TEXT


ID : [a-zA-Z][a-zA-Z0-9_]* ;

fragment LITERAL : NUMBER | CHAR | TEXT ;
CHAR : '\''  (PRINTINGCHAR | ESCAPE | '"') '\'' ;
TEXT : '"' (PRINTINGCHAR | ESCAPE)* '"' ;

fragment ESCAPE : '\\' 'a'   | '\\' 'b'   | '\\' 'f'   | '\\' 'n'   | '\\' 'r'
       | '\\' 't'   | '\\' 'v'   | '\\' '\\'   | '\\' '\''   | '\\' '"'
       | '\\' ( '0' | '1' | '2' | '3' ) OCTALDIGIT OCTALDIGIT
       | '\\x' HEXDIGIT HEXDIGIT
       | '\\u' HEXDIGIT HEXDIGIT HEXDIGIT HEXDIGIT
       | '\\U' HEXDIGIT HEXDIGIT HEXDIGIT HEXDIGIT HEXDIGIT HEXDIGIT
           ;

NUMBER : DIGIT DIGIT* 
          | DIGIT DIGIT* '_' HEXDIGIT HEXDIGIT*
          ;

fragment PRINTINGCHAR : LETTER | DIGIT | OTHERCHAR;

fragment DIGIT : '0' | '1' | '2' | '3' | '4' | '5' | '6' | '7' | '8' | '9';

fragment HEXDIGIT : DIGIT | 'A' | 'B' | 'C' | 'D' | 'E' | 'F'
                 | 'a' | 'b' | 'c' | 'd' | 'e' | 'f'
                 ;

fragment OCTALDIGIT : '0' | '1' | '2' | '3' | '4' | '5' | '6' | '7' ;               

fragment LETTER : [a-zA-Z];

fragment OTHERCHAR : ' ' | '!' | '#' | '$' | '%' | '&' | '(' | ')'
          | '*' | '+' | ',' | '-' | '.' | '/' | ':' | ';'
          | '<' | '=' | '>' | '?' | '@' | '[' | ']' | '^'
          | '_' | '`' | '{' | '|' | '}' | '~'
          | EXTENDEDCHAR
          ;

fragment EXTENDEDCHAR : [\u00A0-\u00FF] ;
