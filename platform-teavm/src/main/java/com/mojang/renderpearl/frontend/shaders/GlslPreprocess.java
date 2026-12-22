package com.mojang.renderpearl.frontend.shaders;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Eagler 26.4: minimal GLSL preprocessor used only for reflection in the browser. Evaluates
 * #define/#undef/#ifdef/#ifndef/#if/#elif/#else/#endif with defined(), !, &&, ||, comparisons
 * and integer literals, strips comments, and returns the active source lines.
 */
public final class GlslPreprocess {
	private GlslPreprocess() {
	}

	public static List<String> activeLines(final String source) {
		String text = stripComments(source);
		Map<String, String> macros = new HashMap<>();
		List<String> out = new ArrayList<>();
		// each frame: {parentActive, thisActive, anyTaken}
		Deque<boolean[]> stack = new ArrayDeque<>();
		boolean active = true;
		for (String raw : text.split("\n")) {
			String line = raw.trim();
			if (line.startsWith("#")) {
				String d = line.substring(1).trim();
				String word = d.split("\\s+", 2)[0];
				String rest = d.length() > word.length() ? d.substring(word.length()).trim() : "";
				switch (word) {
					case "ifdef", "ifndef", "if" -> {
						boolean cond = word.equals("ifdef") ? macros.containsKey(rest)
								: word.equals("ifndef") ? !macros.containsKey(rest) : eval(rest, macros) != 0;
						stack.push(new boolean[] { active, active && cond, cond });
						active = active && cond;
					}
					case "elif" -> {
						boolean[] f = stack.peek();
						if (f != null) {
							boolean cond = !f[2] && eval(rest, macros) != 0;
							f[1] = f[0] && cond;
							f[2] |= cond;
							active = f[1];
						}
					}
					case "else" -> {
						boolean[] f = stack.peek();
						if (f != null) {
							f[1] = f[0] && !f[2];
							f[2] = true;
							active = f[1];
						}
					}
					case "endif" -> {
						boolean[] f = stack.poll();
						active = f != null ? f[0] : true;
					}
					case "define" -> {
						if (active) {
							String[] parts = rest.split("\\s+", 2);
							if (!parts[0].isEmpty() && !parts[0].contains("(")) {
								macros.put(parts[0], parts.length > 1 ? parts[1].trim() : "");
							}
						}
					}
					case "undef" -> {
						if (active) {
							macros.remove(rest);
						}
					}
					default -> {
					}
				}
				continue;
			}
			if (active) {
				out.add(raw);
			}
		}
		return out;
	}

	private static String stripComments(final String s) {
		StringBuilder sb = new StringBuilder(s.length());
		int i = 0;
		while (i < s.length()) {
			if (s.startsWith("//", i)) {
				while (i < s.length() && s.charAt(i) != '\n') {
					i++;
				}
			} else if (s.startsWith("/*", i)) {
				int end = s.indexOf("*/", i + 2);
				int stop = end < 0 ? s.length() : end + 2;
				for (int j = i; j < stop; j++) {
					if (s.charAt(j) == '\n') {
						sb.append('\n');
					}
				}
				i = stop;
			} else {
				sb.append(s.charAt(i++));
			}
		}
		return sb.toString();
	}

	// ---- tiny expression evaluator ----
	private static long eval(final String expr, final Map<String, String> macros) {
		try {
			Parser p = new Parser(expr, macros);
			long v = p.or();
			return v;
		} catch (RuntimeException e) {
			return 0;
		}
	}

	private static final class Parser {
		private final String s;
		private final Map<String, String> macros;
		private int i;

		Parser(final String s, final Map<String, String> macros) {
			this.s = s;
			this.macros = macros;
		}

		private void ws() {
			while (this.i < this.s.length() && Character.isWhitespace(this.s.charAt(this.i))) {
				this.i++;
			}
		}

		private boolean eat(final String t) {
			this.ws();
			if (this.s.startsWith(t, this.i)) {
				this.i += t.length();
				return true;
			}
			return false;
		}

		long or() {
			long v = this.and();
			while (this.eat("||")) {
				long r = this.and();
				v = (v != 0 || r != 0) ? 1 : 0;
			}
			return v;
		}

		long and() {
			long v = this.cmp();
			while (this.eat("&&")) {
				long r = this.cmp();
				v = (v != 0 && r != 0) ? 1 : 0;
			}
			return v;
		}

		long cmp() {
			long v = this.unary();
			while (true) {
				if (this.eat("==")) {
					v = v == this.unary() ? 1 : 0;
				} else if (this.eat("!=")) {
					v = v != this.unary() ? 1 : 0;
				} else if (this.eat(">=")) {
					v = v >= this.unary() ? 1 : 0;
				} else if (this.eat("<=")) {
					v = v <= this.unary() ? 1 : 0;
				} else if (this.eat(">")) {
					v = v > this.unary() ? 1 : 0;
				} else if (this.eat("<")) {
					v = v < this.unary() ? 1 : 0;
				} else {
					return v;
				}
			}
		}

		long unary() {
			if (this.eat("!")) {
				return this.unary() == 0 ? 1 : 0;
			}
			if (this.eat("(")) {
				long v = this.or();
				this.eat(")");
				return v;
			}
			this.ws();
			int start = this.i;
			while (this.i < this.s.length() && (Character.isLetterOrDigit(this.s.charAt(this.i)) || this.s.charAt(this.i) == '_')) {
				this.i++;
			}
			String tok = this.s.substring(start, this.i);
			if (tok.equals("defined")) {
				boolean paren = this.eat("(");
				this.ws();
				int st = this.i;
				while (this.i < this.s.length() && (Character.isLetterOrDigit(this.s.charAt(this.i)) || this.s.charAt(this.i) == '_')) {
					this.i++;
				}
				String name = this.s.substring(st, this.i);
				if (paren) {
					this.eat(")");
				}
				return this.macros.containsKey(name) ? 1 : 0;
			}
			if (tok.isEmpty()) {
				throw new IllegalStateException("bad expr");
			}
			if (Character.isDigit(tok.charAt(0))) {
				return Long.parseLong(tok.replaceAll("[uUlL]+$", ""));
			}
			String val = this.macros.get(tok);
			if (val == null || val.isEmpty()) {
				return 0;
			}
			try {
				return Long.parseLong(val.trim());
			} catch (NumberFormatException e) {
				return 0;
			}
		}
	}
}
