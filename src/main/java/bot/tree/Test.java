package bot.tree;

import works.lysenko.tree.base.Leaf;
import works.lysenko.util.apis.exception.checked.SafeguardException;

/**
 * Starter root scenario stub. Replace or expand into your application's entry-point scenario tree.
 */
@SuppressWarnings("unused")
public class Test extends Leaf {

    @Override
    public final boolean fits() {

        return true;
    }

    @Override
    public final void action() throws SafeguardException {

        // Entry-point actions (e.g. openUrl / sign-in navigation) go here
    }

    @Override
    public final boolean verify() throws SafeguardException {

        return true;
    }
}
