package de.uniheidelberg.ziti.configdb.views;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.eclipse.jface.viewers.IStructuredContentProvider;
import org.eclipse.jface.viewers.Viewer;

public class AttributeTableContentProvider implements IStructuredContentProvider
{
    public class Entry
    {
        public String name;
        public String value;

        public Entry(final Map.Entry<String, String> e)
        {
            this.name = e.getKey();
            this.value = e.getValue();
        }
    }

    @Override
    public void dispose()
    {
        // TODO Auto-generated method stub

    }

    @Override
    public Object[] getElements(Object inputElement)
    {
        if (!(inputElement instanceof Map))
        {
            return null;
        }
        @SuppressWarnings("unchecked")
        final Map<String, String> attributes = (Map<String, String>) inputElement;
        final List<Entry> l = attributes.entrySet().parallelStream()
                .map(Entry::new).collect(Collectors.toList());
        final Entry[] ret = new Entry[l.size()];
        return l.toArray(ret);
    }

    @Override
    public void inputChanged(Viewer viewer, Object oldInput, Object newInput)
    {
        // TODO Auto-generated method stub

    }
}
