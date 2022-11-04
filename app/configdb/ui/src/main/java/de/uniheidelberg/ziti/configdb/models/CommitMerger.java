package de.uniheidelberg.ziti.configdb.models;

import java.util.Set;

/**
 * Functions to merge two commits, keeping as much history information as
 * possible.
 * 
 * @author Michael Ritzert <michael.ritzert@ziti.uni-heidelberg.de>
 * @since 0.3.2
 */
public class CommitMerger
{
    /** Perform the actual tree merger. */
    public static void mergeTrees(final NodeData into, final NodeData from)
    {
        for (NodeData nf : from)
        {
            // see if into has an equivalent child node
            boolean matched = false;
            for (NodeData ni : into)
            {
                if (ni.isEquivalent(nf))
                {
                    mergeTrees(ni, nf);
                    matched = true;
                    break;
                }
            }
            // no equivalent node found => copy the branch
            if (!matched)
            {
                try
                {
                    into.addChild(nf.clone());
                }
                catch (CloneNotSupportedException e)
                {
                    e.printStackTrace();
                }
            }
        }
    }

    /**
     * Take a configuration tree and a set of branches to be copied. Remove
     * branches that are to be omitted.
     */
    public static void pruneUnselectedBranches(final NodeData node,
            final Set<NodeData> toBeCopied)
    {
        if (node.isLeaf())
        {
            return;
        }

        if (!toBeCopied.contains(node))
        {
            final NodeData p = node.getParent();
            p.removeChild(node);
        }
        else
        {
            for (NodeData n : node)
            {
                pruneUnselectedBranches(n, toBeCopied);
            }
        }
    }
}
