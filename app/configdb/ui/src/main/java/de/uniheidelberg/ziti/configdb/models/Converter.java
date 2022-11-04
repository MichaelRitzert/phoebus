package de.uniheidelberg.ziti.configdb.models;

import java.util.Set;

public class Converter
{

    public void run()
    {
        final ConfigurationTree d = LoadedConfiguration.getInstance()
                .getCurrentTree();
        if (null == d)
        {
            return;
        }
        final NodeData root = d.rootNode();
        Set<NodeData> DHEs = root.findChildren("DHEs");
        if (DHEs.size() != 1)
        {
            System.out.println("DHEs != 1");
            return;
        }
        Set<NodeData> DHE = DHEs.iterator().next().findChildren("DHE");
        DHE.forEach(dhe -> {
            Set<NodeData> ASICs = dhe.findChildren("ASICs");
            if (ASICs.size() != 1)
            {
                System.out.println("ASICs != 1");
                return;
            }
            Set<NodeData> DCD = ASICs.iterator().next().findChildren("DCD");
            DCD.forEach(dcd -> replaceByByteArray(dcd, "pixel", "pixels"));
            Set<NodeData> DHP = ASICs.iterator().next().findChildren("DHP");
            DHP.forEach(dhp -> replaceByByteArray(dhp, "maskdcd", "maskdcds"));
        });
    }

    private static void replaceByByteArray(NodeData parent, String oldPrefix,
            String newName)
    {
        Set<NodeData> in = parent.findChildren(oldPrefix + "[0-9]{3}");
        if (in.size() != 256)
        {
            System.out.println(oldPrefix + " length != 256");
        }
        byte[] cdata = new byte[32];
        in.forEach(item -> {
            if (!(item instanceof IntegerLeafData))
            {
                System.out.println("Not integer");
                return;
            }
            IntegerLeafData v = (IntegerLeafData) item;
            long val = v.getValue();
            if (val < 0 || val > 1)
            {
                System.out.println("not boolean");
                return;
            }
            parent.removeChild(item);
            int id = Integer
                    .parseInt(item.getName().substring(oldPrefix.length()));
            if (id > 255) {
                System.out.println("id > 255");
                return;
            }
            cdata[id / 8] |= (val << (id % 8));
        });
        new CDataLeafData(parent, newName, cdata).addAttribute("pvname", ":" + newName);;
        System.out.println("Success");
    }

}
