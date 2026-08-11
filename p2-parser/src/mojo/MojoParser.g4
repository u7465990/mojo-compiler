parser grammar MojoParser;

options {
  tokenVocab = MojoLexer;
}

@header {
package mojo;
}

unit : decl* block? EOF ;

block : '{' decl* stmt* '}' ;

decl : 'const' constDecl (',' constDecl)* ';' 
     | 'type' typeDecl (',' typeDecl)* ';'
     | 'var' varDecl (',' varDecl)* ';'
     | 'proc' procDecl
     ;

constDecl : ID (':' type)? '=' constExpr ;

typeDecl : ID '=' type ;

varDecl : idList (':' type)? ('=' expr)? ;

procDecl : ID signature (block | ';') ;

signature : '(' formals ')' (':' type)? ;

formals : (formal (';' formal)* ';'?)? ;

formal : idList ':' type ;

stmt : block        # BlockStmt
     | assignSt     # AssignStmt
     | callSt       # CallStmt
     | breakSt      # BreakStmt
     | forSt        # ForStmt
     | ifSt         # IfStmt
     | loopSt       # LoopStmt
     | returnSt     # ReturnStmt
     ;

assignSt : expr '=' expr ';' ;
callSt   : expr '(' (actual (',' actual)*)? ')' ';' ;
breakSt  : 'break' ';' ;
forSt    : 'for' ID '=' expr 'to' expr ('by' expr)? 'loop' stmt ;
ifSt     : 'if' expr 'then' stmt ('else' stmt)? ;
loopSt   : ('while' expr)? 'loop' stmt ('until' expr ';')? ;
returnSt : 'return' expr? ';' ;

actual : type | expr ;

type : typeName       # namedType
     | arrayType      # arrayTypeAlt
     | objectType     # objectTypeAlt
     | procType       # procTypeAlt
     | refType        # refTypeAlt
     | '(' type ')'   # parenType
     ;

arrayType : '[' ']' type ;

objectType : (typeName)? 'object' '{' members '}' ('object' '{' members '}')* ;

procType : 'proc' signature ;

refType : '^' type ;

members : (member (';' member)* ';'?)? ;

member : field | method | override ;

field : idList ':' type ;

method : ID signature ('=' constExpr)? ;

override : ID '=' constExpr ;

constExpr : expr ;

expr : e0 ;

e0 : e1 ('||' e1)* ;
e1 : e2 ('&&' e2)* ;
e2 : e3 (eqop e3)* ;
e3 : e4 (relop e4)* ;
e4 : e5 (addop e5)* ;
e5 : e6 (mulop e6)* ;
e6 : unop* e7 ;
e7 : e8 selector* ;
e8 : ID                # namedExpr
   | NUMBER            # numExpr
   | CHAR              # charExpr
   | TEXT              # textExpr
   | '(' expr ')'      # parenExpr
   ;

eqop : '==' | '!=' ;
relop : '<' | '<=' | '>' | '>=' ;
addop : '+' | '-' ;
mulop : '*' | '/' | '%' ;
unop : '+' | '-' | '!' | '&' ;

selector : '^'                               # derefSelector
         | '.' ID                            # memberSelector
         | '[' expr ']'                      # indexSelector
         | '(' (actual (',' actual)*)? ')'   # callSelector
         ;

idList : ID (',' ID)* ;
typeName : ID ;