package cwlib.resources;

import java.util.HashMap;

import cwlib.types.data.GUID;
import cwlib.util.FileIO;
import cwlib.util.Strings;

public class RGuidSubst extends HashMap<GUID, GUID>
{
    public static RGuidSubst LBP2_TO_LBP1_PLANS =
        RGuidSubst.fromCSV(FileIO.getResourceFileAsString("/poppet_lbp1.txt"));
    public static RGuidSubst LBP2_TO_LBP1_GMATS =
        RGuidSubst.fromCSV(FileIO.getResourceFileAsString("/gmat_lbp1.txt"));

    public static RGuidSubst fromCSV(String data)
    {
        RGuidSubst subst = new RGuidSubst();
        if (data == null || data.isBlank()) return subst;

        String[] lines = data.split("\\R");
        for (String line : lines)
        {
            line = line.replaceAll("\\s", "");
            if (line.isEmpty() || line.startsWith("#")) continue;

            String[] row = line.split(",", -1);
            if (row.length < 2 || row[0].isEmpty() || row[1].isEmpty()) continue;
            subst.put(Strings.getGUID(row[0]), Strings.getGUID(row[1]));
        }
        return subst;
    }
}
