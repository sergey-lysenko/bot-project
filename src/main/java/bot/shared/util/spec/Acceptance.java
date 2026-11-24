package bot.shared.util.spec;

import static bot.shared.util.spec.PropEnum._TESTS_MINIMAL_ACCEPTANCE;

/**
 * Convenience accessor for minimal acceptance mode ({@code .tests.minimal.acceptance}).
 */
public record Acceptance() {

    public static final boolean minimal = _TESTS_MINIMAL_ACCEPTANCE.get();
}
