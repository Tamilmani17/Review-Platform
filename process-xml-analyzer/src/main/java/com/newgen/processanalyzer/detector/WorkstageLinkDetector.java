package com.newgen.processanalyzer.detector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import com.newgen.processanalyzer.diff.XmlHelper;
import com.newgen.processanalyzer.model.BusinessCategory;
import com.newgen.processanalyzer.model.BusinessChange;
import com.newgen.processanalyzer.model.BusinessPropertyChange;
import com.newgen.processanalyzer.model.ChangeType;
import com.newgen.processanalyzer.model.XmlDifference;
import com.newgen.processanalyzer.zip.ProcessInventory;
import com.newgen.processanalyzer.zip.ProcessXmlFile;

public class WorkstageLinkDetector implements BusinessChangeDetector {

    public static final String FILE_NAME = "PMWWORKSTAGELINKTABLE.xml";

    @Override
    public boolean supports(String fileName) {
        return FILE_NAME.equalsIgnoreCase(fileName);
    }

    @Override
    public List<BusinessChange> detect(ProcessXmlFile beforeFile, ProcessXmlFile afterFile, List<XmlDifference> rawDiffs,
            ProcessInventory beforeInventory, ProcessInventory afterInventory) {
        List<BusinessChange> changes = new ArrayList<BusinessChange>();

        Map<String, LinkModel> beforeLinks = parseLinks(beforeFile);
        Map<String, LinkModel> afterLinks = parseLinks(afterFile);

        Map<String, String> afterNames = getActivityNameLookup(afterInventory);
        Map<String, String> beforeNames = getActivityNameLookup(beforeInventory);

        // 1. Added Connections
        for (Map.Entry<String, LinkModel> entry : afterLinks.entrySet()) {
            String key = entry.getKey();
            LinkModel afterModel = entry.getValue();

            if (!beforeLinks.containsKey(key)) {
                String srcName = resolveName(afterModel.sourceId, afterNames);
                String tgtName = resolveName(afterModel.targetId, afterNames);

                List<BusinessPropertyChange> props = new ArrayList<BusinessPropertyChange>();
                props.add(new BusinessPropertyChange("Source Workstep", null, srcName + " (ID: " + afterModel.sourceId + ")"));
                props.add(new BusinessPropertyChange("Target Workstep", null, tgtName + " (ID: " + afterModel.targetId + ")"));
                props.add(new BusinessPropertyChange("Connection ID", null, afterModel.connectionId));

                String title = "Added Connection: " + srcName + " → " + tgtName;
                String desc = "New routing transition link established between \"" + srcName + "\" and \"" + tgtName + "\"";

                List<XmlDifference> techDiffs = Collections.singletonList(
                        new XmlDifference(FILE_NAME, "/PMWWORKSTAGELINKTABLE/RowData[ConnectionId='" + afterModel.connectionId + "']",
                                "ELEMENT_ADDED", null, "New connection link", null, afterModel.rawXml));

                changes.add(new BusinessChange("CHG-LNK-" + afterModel.connectionId, BusinessCategory.ROUTING_LINK,
                        ChangeType.ADDED, "Routing Connection", afterModel.connectionId, srcName + " → " + tgtName,
                        title, desc, FILE_NAME, "/PMWWORKSTAGELINKTABLE/RowData[ConnectionId='" + afterModel.connectionId + "']",
                        props, techDiffs));
            }
        }

        // 2. Removed Connections
        for (Map.Entry<String, LinkModel> entry : beforeLinks.entrySet()) {
            String key = entry.getKey();
            LinkModel beforeModel = entry.getValue();

            if (!afterLinks.containsKey(key)) {
                String srcName = resolveName(beforeModel.sourceId, beforeNames);
                String tgtName = resolveName(beforeModel.targetId, beforeNames);

                List<BusinessPropertyChange> props = new ArrayList<BusinessPropertyChange>();
                props.add(new BusinessPropertyChange("Source Workstep", srcName + " (ID: " + beforeModel.sourceId + ")", null));
                props.add(new BusinessPropertyChange("Target Workstep", tgtName + " (ID: " + beforeModel.targetId + ")", null));
                props.add(new BusinessPropertyChange("Connection ID", beforeModel.connectionId, null));

                String title = "Removed Connection: " + srcName + " → " + tgtName;
                String desc = "Routing transition link removed between \"" + srcName + "\" and \"" + tgtName + "\"";

                List<XmlDifference> techDiffs = Collections.singletonList(
                        new XmlDifference(FILE_NAME, "/PMWWORKSTAGELINKTABLE/RowData[ConnectionId='" + beforeModel.connectionId + "']",
                                "ELEMENT_REMOVED", "Connection link", null, beforeModel.rawXml, null));

                changes.add(new BusinessChange("CHG-LNK-" + beforeModel.connectionId, BusinessCategory.ROUTING_LINK,
                        ChangeType.REMOVED, "Routing Connection", beforeModel.connectionId, srcName + " → " + tgtName,
                        title, desc, FILE_NAME, "/PMWWORKSTAGELINKTABLE/RowData[ConnectionId='" + beforeModel.connectionId + "']",
                        props, techDiffs));
            }
        }

        return changes;
    }

    private static String resolveName(String id, Map<String, String> names) {
        if (id == null) return "Unknown";
        String n = names.get(id);
        return n != null ? n : "Activity " + id;
    }

    private static Map<String, String> getActivityNameLookup(ProcessInventory inventory) {
        Map<String, String> names = new HashMap<String, String>();
        if (inventory == null) return names;
        ProcessXmlFile actFile = inventory.getFile(WorkstepChangeDetector.FILE_NAME);
        if (actFile == null || actFile.isEmpty()) return names;

        Document doc = XmlHelper.parseXml(actFile.getXmlString());
        if (doc == null || doc.getDocumentElement() == null) return names;

        List<Element> rows = XmlHelper.getChildElements(doc.getDocumentElement(), "RowData");
        for (Element row : rows) {
            String id = XmlHelper.getChildText(row, "ActivityId");
            String name = XmlHelper.getChildText(row, "ActivityName");
            if (!id.isEmpty() && !name.isEmpty()) {
                names.put(id, name);
            }
        }
        return names;
    }

    private static Map<String, LinkModel> parseLinks(ProcessXmlFile file) {
        Map<String, LinkModel> map = new LinkedHashMap<String, LinkModel>();
        if (file == null || file.isEmpty()) return map;

        Document doc = XmlHelper.parseXml(file.getXmlString());
        if (doc == null || doc.getDocumentElement() == null) return map;

        List<Element> rows = XmlHelper.getChildElements(doc.getDocumentElement(), "RowData");
        for (Element row : rows) {
            String connId = XmlHelper.getChildText(row, "ConnectionId");
            String srcId = XmlHelper.getChildText(row, "SourceId");
            String tgtId = XmlHelper.getChildText(row, "TargetId");

            LinkModel model = new LinkModel();
            model.connectionId = connId;
            model.sourceId = srcId;
            model.targetId = tgtId;
            model.type = XmlHelper.getChildText(row, "Type");
            model.rawXml = XmlHelper.nodeToString(row);

            String key = srcId + "->" + tgtId;
            map.put(key, model);
        }
        return map;
    }

    private static class LinkModel {
        String connectionId;
        String sourceId;
        String targetId;
        String type;
        String rawXml;
    }
}
