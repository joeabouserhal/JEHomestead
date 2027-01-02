package com.jehomestead.gametest;

/** Ends a picture test when something in it went wrong. */
public final class Checks {
	private Checks() {
	}

	public static void check(boolean right, String problem) {
		if (!right) {
			throw new AssertionError(problem);
		}
	}
}
