# Codegen tests

Each `<name>.mj` is a Mojo source file paired with a `<name>.mj.out` containing
the expected stdout. Tests print via the C runtime (`putchar` declared as a
body-less external proc), so they can be diffed against the expected output
after compile + assemble + link + run.

To build and run one:

```bash
./mj.sh -main -target=x64-osx tests/<name>.mj   # produces tests/<name>.s
gcc --target=x86_64-apple-macos -o bin/<name> tests/<name>.s
bin/<name>
```

`grade.sh` runs the whole suite.

## What each test exercises

Expected output is shown with `␤` representing a newline.

| Test | Patterns it exercises | Expected output |
|---|---|---|
| `byte_init` | sized immediate store to global (`movb $imm,…(%rip)`) | `A␤` |
| `byte_assign` | sized register-source store via `%al` staging, `movsbq` load | `B␤` |
| `byte_array` | byte array indexing with constant index, range checks | `Hi!␤` |
| `byte_locals` | frame-local byte array, while loop | `ABCDE␤` |
| `count_high` | recursion, global R-M-W, byte R-M-W with range check, `var` array param, integer printing via DIV/MOD | `(I!␤2␤55␤7␤10␤` |
| `arith` | general `imulq`/`idivq`/MOD via `%rdx`, strength reduction `*8`→`salq $3` and `/4`→`sarq $2`, unary minus | `21␤13␤68␤4␤1␤-17␤136␤4␤119␤2␤` |
| `forloop` | `for ... to ... loop` and `for ... by step ...` | `ABCDE␤1 3 5 7 9 ␤` |
| `manyargs` | 8-argument call (last 2 spilled to stack at `+8(%rsp)`/`+16(%rsp)`, read by callee at `+16(%rbp)`/`+24(%rbp)`) | `36␤360␤` |
| `nested` | nested procedures with static link captured in `%r10` | `17␤30␤` |
| `proc_var` | indirect call (`call *%reg`) via procedure-typed parameter | `10␤36␤42␤` |
| `bool_logic` | short-circuit `&&` and `||` with side-effect detection | `Y␤0␤YY␤2␤` |
| `compare` | all 6 conditional branches (`je`/`jne`/`jl`/`jg`/`jle`/`jge`), both true and false cases | `=:Y␤=:N␤!:Y␤!:N␤<:Y␤<:N␤>:Y␤>:N␤L:Y␤L:N␤G:Y␤G:N␤` |
| `record` | record field load/store with computed offsets, `var` record parameter | `25␤13 24␤` |
| `pointer` | reference type, `New` heap allocation, `^` dereference for both load and store, aliasing | `42 43␤99␤` |
| `sib` | `disp(base, index, scale)` SIB addressing — scale-8 (int array) load/store, scale-1 (byte array) load/store, immediate-source SIB store, sized-register SIB store via `%al` staging | `140␤ABCDE␤99␤` |
| `objects` | object types with overridden methods — vtable load + indirect `call *%reg`, dynamic dispatch when subtype is passed where supertype is expected | `4␤400␤4000␤` |
| `multidim` | 2-D array `[i][j]` — outer index strength-reduces to `salq`, inner index folds into SIB `disp(base,j,8)`; SIB composing with strength reduction | `0 11 22 33 ␤20 21 22 23 ␤` |
| `divmod` | `idivq` with `cqto` sign-extension across all four sign combinations of dividend/divisor; verifies the frontend's trunc→floor adjustment so `/` and `%` follow Mojo's floor-quotient spec | `2␤1␤-3␤2␤-3␤-2␤2␤-1␤` |
| `bigconst` | 64-bit immediate constants outside the signed-32 range — exercises the `movabsq $imm,%rN` arm of CONST. **x64-only**: the interpreter target's `int` is 32-bit and rejects these literals at parse time. | `9999999999␤-9999999999␤10000000000␤19999999998␤1234567890123␤1234567890␤` |
| `cmpconstleft` | All six comparisons with the constant on the LEFT operand — exercises the `CONST32 vs Exp` CJUMP arms that swap operands and reverse the predicate (`5 < x` → `cmpq $5,x; jg ...`) | `=:Y␤=:N␤!:Y␤!:N␤<:Y␤<:N␤>:Y␤>:N␤L:Y␤L:N␤G:Y␤G:N␤` |
| `mixedrec` | Record `{ r: byte; g: byte; b: byte; alpha: int }` — sized field load/store at distinct offsets within the same record, sign-extending byte loads, `var` record parameter for in-place mutation | `100␤-50␤25␤255␤90␤-60␤15␤256␤` |
| `procfield` | Records with procedure-typed fields, calling through them — record load + indirect call, including a pipeline of two field calls | `10␤36␤36␤25␤` |
| `breakret` | Early `return` from inside a `while` and `break` from a bare `loop` — control-flow shapes that don't fall through naturally; verifies trace-scheduler layout and return-sink reachability | `6␤-1␤42␤` |
| `sets` | `set of T` types — exercises the IR's bitwise `OR`/`AND`/`XOR`/`NOR` arms via Mojo's set arithmetic (`+`, `-`, `*`, `/`), plus `Incl`/`Excl` for imperative mutation and `<=` for membership probing. (User-level Mojo has no bitwise operators, so set ops are the only way to reach these BINOP variants from source.) | `RB␤GY␤RGBY␤␤RB␤GY␤GB␤` |
