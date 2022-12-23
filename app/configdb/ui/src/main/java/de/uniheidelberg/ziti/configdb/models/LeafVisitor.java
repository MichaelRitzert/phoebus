package de.uniheidelberg.ziti.configdb.models;

/** @since 0.2.0 */
public interface LeafVisitor
{
    /** @returns false if the iteration shall be stopped. */
    public boolean visit(LeafData n, Object userData);
}
