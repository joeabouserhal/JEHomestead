package com.jehomestead.gametest;

/** Ends a picture test when something in it went wrong. */
final class Checks {
	private Checks() {
	}

	static void check(boolean right, String problem) {
		if (!right) {
			throw new AssertionError(problem);
		}
	}
}
