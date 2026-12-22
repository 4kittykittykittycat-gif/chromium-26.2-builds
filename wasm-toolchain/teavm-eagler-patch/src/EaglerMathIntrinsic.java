package org.teavm.backend.wasm.intrinsics.gc;

import org.teavm.ast.InvocationExpr;
import org.teavm.backend.wasm.model.expression.WasmExpression;
import org.teavm.backend.wasm.model.expression.WasmFloatType;
import org.teavm.backend.wasm.model.expression.WasmFloatUnary;
import org.teavm.backend.wasm.model.expression.WasmFloatUnaryOperation;

/**
 * Eagler: Math.floor / ceil / sqrt / rint as single Wasm instructions. Stock TeaVM imports them
 * from JavaScript (teavmMath.*), so every call crosses the Wasm/JS boundary; world generation
 * floors and square-roots constantly. The Wasm f64 instructions are IEEE-754 exact and match
 * Java's definitions (rint = round-half-even = f64.nearest).
 */
public class EaglerMathIntrinsic implements WasmGCIntrinsic {
    private final WasmFloatUnaryOperation operation;

    public EaglerMathIntrinsic(WasmFloatUnaryOperation operation) {
        this.operation = operation;
    }

    @Override
    public WasmExpression apply(InvocationExpr invocation, WasmGCIntrinsicContext context) {
        return new WasmFloatUnary(WasmFloatType.FLOAT64, operation, context.generate(invocation.getArguments().get(0)));
    }
}
