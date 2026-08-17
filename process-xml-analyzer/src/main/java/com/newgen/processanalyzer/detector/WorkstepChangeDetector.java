package com.newgen.processanalyzer.detector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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

public class WorkstepChangeDetector implements BusinessChangeDetector {

    public static final String FILE_NAME = "PMWActivityTable.xml";

    @Override
    public boolean supports(String fileName) {
        return FILE_NAME.equalsIgnoreCase(fileName);
    }

    @Override
    public List<BusinessChange> detect(ProcessXmlFile beforeFile, ProcessXmlFile afterFile, List<XmlDifference> rawDiffs,
            ProcessInventory beforeInventory, ProcessInventory afterInventory) {
        List<BusinessChange> changes = new ArrayList<BusinessChange>();

        Map<String, ActivityModel> beforeActivities = parseActivities(beforeFile);
        Map<String, ActivityModel> afterActivities = parseActivities(afterFile);

        // Build global activity name maps for target lookup
        Map<String, String> beforeNameMap = buildNameMap(beforeActivities);
        Map<String, String> afterNameMap = buildNameMap(afterActivities);

        // 1. Detect Added Activities (in After but not in Before)
        for (Map.Entry<String, ActivityModel> entry : afterActivities.entrySet()) {
            String actId = entry.getKey();
            ActivityModel afterModel = entry.getValue();

            if (!beforeActivities.containsKey(actId)) {
                BusinessCategory category = resolveCategory(afterModel.activityType);
                String typeLabel = resolveTypeLabel(afterModel.activityType);

                List<BusinessPropertyChange> props = new ArrayList<BusinessPropertyChange>();
                props.add(new BusinessPropertyChange("Activity ID", null, afterModel.activityId));
                props.add(new BusinessPropertyChange("Activity Name", null, afterModel.activityName));
                props.add(new BusinessPropertyChange("Activity Type", null, typeLabel));
                if (afterModel.targetActivity != null && !afterModel.targetActivity.isEmpty() && !"0".equals(afterModel.targetActivity)) {
                    String targetName = afterNameMap.get(afterModel.targetActivity);
                    String displayTarget = targetName != null ? targetName + " (" + afterModel.targetActivity + ")" : afterModel.targetActivity;
                    props.add(new BusinessPropertyChange("Target Routing", null, displayTarget));
                }
                if (afterModel.duration != null && !afterModel.duration.isEmpty() && !"0D0H0M".equals(afterModel.duration)) {
                    props.add(new BusinessPropertyChange("Duration / SLA", null, afterModel.duration));
                }
                if (afterModel.description != null && !afterModel.description.isEmpty()) {
                    props.add(new BusinessPropertyChange("Description", null, afterModel.description));
                }

                String title = "Added " + (category == BusinessCategory.DECISION ? "Decision" : "Workstep") + " \"" + afterModel.activityName + "\"";
                String description = "New " + typeLabel.toLowerCase() + " added with ID " + afterModel.activityId;

                List<XmlDifference> techDiffs = Collections.singletonList(
                        new XmlDifference(FILE_NAME, "/PMWActivityTable/RowData[ActivityId='" + actId + "']",
                                "ELEMENT_ADDED", null, "New RowData entry", null, afterModel.rawXml));

                changes.add(new BusinessChange("CHG-WS-" + actId, category, ChangeType.ADDED,
                        typeLabel, afterModel.activityId, afterModel.activityName, title, description,
                        FILE_NAME, "/PMWActivityTable/RowData[ActivityId='" + actId + "']", props, techDiffs));
            }
        }

        // 2. Detect Removed Activities (in Before but not in After)
        for (Map.Entry<String, ActivityModel> entry : beforeActivities.entrySet()) {
            String actId = entry.getKey();
            ActivityModel beforeModel = entry.getValue();

            if (!afterActivities.containsKey(actId)) {
                BusinessCategory category = resolveCategory(beforeModel.activityType);
                String typeLabel = resolveTypeLabel(beforeModel.activityType);

                List<BusinessPropertyChange> props = new ArrayList<BusinessPropertyChange>();
                props.add(new BusinessPropertyChange("Activity ID", beforeModel.activityId, null));
                props.add(new BusinessPropertyChange("Activity Name", beforeModel.activityName, null));
                props.add(new BusinessPropertyChange("Activity Type", typeLabel, null));

                String title = "Removed " + (category == BusinessCategory.DECISION ? "Decision" : "Workstep") + " \"" + beforeModel.activityName + "\"";
                String description = typeLabel + " removed from process definition (ID " + beforeModel.activityId + ")";

                List<XmlDifference> techDiffs = Collections.singletonList(
                        new XmlDifference(FILE_NAME, "/PMWActivityTable/RowData[ActivityId='" + actId + "']",
                                "ELEMENT_REMOVED", "RowData entry", null, beforeModel.rawXml, null));

                changes.add(new BusinessChange("CHG-WS-" + actId, category, ChangeType.REMOVED,
                        typeLabel, beforeModel.activityId, beforeModel.activityName, title, description,
                        FILE_NAME, "/PMWActivityTable/RowData[ActivityId='" + actId + "']", props, techDiffs));
            }
        }

        // 3. Detect Modified Activities (present in both with changes)
        for (Map.Entry<String, ActivityModel> entry : beforeActivities.entrySet()) {
            String actId = entry.getKey();
            ActivityModel beforeModel = entry.getValue();
            ActivityModel afterModel = afterActivities.get(actId);

            if (afterModel != null) {
                List<BusinessPropertyChange> propDiffs = compareActivityModels(beforeModel, afterModel, beforeNameMap, afterNameMap);
                if (!propDiffs.isEmpty()) {
                    BusinessCategory category = resolveCategory(afterModel.activityType);
                    String typeLabel = resolveTypeLabel(afterModel.activityType);

                    String title = "Modified " + (category == BusinessCategory.DECISION ? "Decision" : "Workstep") + " \"" + afterModel.activityName + "\"";
                    String description = "Configuration properties updated on " + typeLabel.toLowerCase() + " (ID " + actId + ")";

                    List<XmlDifference> techDiffs = filterDiffsForActivity(rawDiffs, actId, beforeModel.rawXml, afterModel.rawXml);

                    changes.add(new BusinessChange("CHG-WS-" + actId, category, ChangeType.MODIFIED,
                            typeLabel, afterModel.activityId, afterModel.activityName, title, description,
                            FILE_NAME, "/PMWActivityTable/RowData[ActivityId='" + actId + "']", propDiffs, techDiffs));
                }
            }
        }

        return changes;
    }

    private static List<BusinessPropertyChange> compareActivityModels(ActivityModel before, ActivityModel after,
            Map<String, String> beforeNameMap, Map<String, String> afterNameMap) {
        List<BusinessPropertyChange> diffs = new ArrayList<BusinessPropertyChange>();

        if (!equals(before.activityName, after.activityName)) {
            diffs.add(new BusinessPropertyChange("Name", before.activityName, after.activityName));
        }

        if (!equals(before.targetActivity, after.targetActivity)) {
            String beforeTarget = formatTarget(before.targetActivity, beforeNameMap);
            String afterTarget = formatTarget(after.targetActivity, afterNameMap);
            diffs.add(new BusinessPropertyChange("Target Routing", beforeTarget, afterTarget));
        }

        if (!equals(before.duration, after.duration)) {
            diffs.add(new BusinessPropertyChange("Duration / SLA", before.duration, after.duration));
        }

        if (!equals(before.neverExpireFlag, after.neverExpireFlag)) {
            diffs.add(new BusinessPropertyChange("Never Expire", "Y".equalsIgnoreCase(before.neverExpireFlag) ? "Yes" : "No",
                    "Y".equalsIgnoreCase(after.neverExpireFlag) ? "Yes" : "No"));
        }

        if (!equals(before.description, after.description) && !isDefaultDesc(before.description, after.description)) {
            diffs.add(new BusinessPropertyChange("Description", before.description, after.description));
        }

        if (!equals(before.swimLaneId, after.swimLaneId)) {
            diffs.add(new BusinessPropertyChange("Swimlane ID", before.swimLaneId, after.swimLaneId));
        }

        if (!equals(before.activityType, after.activityType)) {
            diffs.add(new BusinessPropertyChange("Activity Type", resolveTypeLabel(before.activityType), resolveTypeLabel(after.activityType)));
        }

        return diffs;
    }

    private static boolean isDefaultDesc(String b, String a) {
        return "Default Description".equalsIgnoreCase(b) && "Default Description".equalsIgnoreCase(a);
    }

    private static String formatTarget(String targetId, Map<String, String> nameMap) {
        if (targetId == null || targetId.isEmpty() || "0".equals(targetId)) {
            return "None (Terminal)";
        }
        String name = nameMap.get(targetId);
        return name != null ? name + " (ID: " + targetId + ")" : "Activity " + targetId;
    }

    private static boolean equals(String a, String b) {
        if (a == null && b == null) return true;
        if (a == null || b == null) return false;
        return a.trim().equals(b.trim());
    }

    private static Map<String, String> buildNameMap(Map<String, ActivityModel> activities) {
        Map<String, String> names = new HashMap<String, String>();
        for (Map.Entry<String, ActivityModel> e : activities.entrySet()) {
            names.put(e.getKey(), e.getValue().activityName);
        }
        return names;
    }

    private static Map<String, ActivityModel> parseActivities(ProcessXmlFile file) {
        Map<String, ActivityModel> map = new LinkedHashMap<String, ActivityModel>();
        if (file == null || file.isEmpty()) return map;

        Document doc = XmlHelper.parseXml(file.getXmlString());
        if (doc == null || doc.getDocumentElement() == null) return map;

        List<Element> rows = XmlHelper.getChildElements(doc.getDocumentElement(), "RowData");
        for (Element row : rows) {
            String actId = XmlHelper.getChildText(row, "ActivityId");
            if (!actId.isEmpty()) {
                ActivityModel model = new ActivityModel();
                model.activityId = actId;
                model.activityName = XmlHelper.getChildText(row, "ActivityName");
                model.activityType = XmlHelper.getChildText(row, "ActivityType");
                model.activitySubType = XmlHelper.getChildText(row, "ActivitySubType");
                model.targetActivity = XmlHelper.getChildText(row, "TargetActivity");
                model.description = XmlHelper.getChildText(row, "Description");
                model.duration = XmlHelper.getChildText(row, "Duration");
                model.neverExpireFlag = XmlHelper.getChildText(row, "NeverExpireFlag");
                model.swimLaneId = XmlHelper.getChildText(row, "SwimLaneId");
                model.rawXml = XmlHelper.nodeToString(row);
                map.put(actId, model);
            }
        }
        return map;
    }

    private static BusinessCategory resolveCategory(String typeCode) {
        if ("7".equals(typeCode)) {
            return BusinessCategory.DECISION;
        }
        return BusinessCategory.WORKSTEP;
    }

    public static String resolveTypeLabel(String typeCode) {
        if ("1".equals(typeCode)) return "Introduction / Start Event";
        if ("2".equals(typeCode)) return "Complete / End Event";
        if ("7".equals(typeCode)) return "Decision Stage";
        if ("10".equals(typeCode)) return "User Workstep";
        if ("3".equals(typeCode)) return "Automated Workstep";
        if ("4".equals(typeCode)) return "Sub-process Activity";
        return "Workstep (Type " + typeCode + ")";
    }

    private static List<XmlDifference> filterDiffsForActivity(List<XmlDifference> rawDiffs, String actId,
            String beforeXml, String afterXml) {
        List<XmlDifference> matched = new ArrayList<XmlDifference>();
        if (rawDiffs != null) {
            for (XmlDifference d : rawDiffs) {
                if (d.getXpath() != null && d.getXpath().contains("RowData") && d.getXpath().contains(actId)) {
                    matched.add(d);
                }
            }
        }
        if (matched.isEmpty()) {
            matched.add(new XmlDifference(FILE_NAME, "/PMWActivityTable/RowData[ActivityId='" + actId + "']",
                    "ELEMENT_MODIFIED", "Activity properties", "Activity properties updated", beforeXml, afterXml));
        }
        return matched;
    }

    private static class ActivityModel {
        String activityId;
        String activityName;
        String activityType;
        String activitySubType;
        String targetActivity;
        String description;
        String duration;
        String neverExpireFlag;
        String swimLaneId;
        String rawXml;
    }
}
