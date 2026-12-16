package com.usk.bedrockassist.form;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class BedrockForm {

    public enum FormType {
        SIMPLE,
        MODAL,
        CUSTOM
    }
    
    private final String formId;
    private final String title;
    private final FormType type;
    private final String backgroundImage;
    private final List<BedrockFormButton> buttons;
    private final Map<String, Object> data;
    
    public BedrockForm(String formId, String title, FormType type) {
        this.formId = formId;
        this.title = title;
        this.type = type;
        this.backgroundImage = null;
        this.buttons = new ArrayList<>();
        this.data = new HashMap<>();
    }
    
    public String getFormId() {
        return formId;
    }
    
    public String getTitle() {
        return title;
    }
    
    public FormType getType() {
        return type;
    }
    
    public List<BedrockFormButton> getButtons() {
        return buttons;
    }
    
    public void addButton(BedrockFormButton button) {
        buttons.add(button);
    }
    
    public void addButton(String text, String iconPath, String actionType, String action) {
        buttons.add(new BedrockFormButton(text, iconPath, actionType, action));
    }
    
    public void setData(String key, Object value) {
        data.put(key, value);
    }
    
    public Object getData(String key) {
        return data.get(key);
    }
    
    public int getButtonCount() {
        return buttons.size();
    }
    
    public String toJson() {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"title\":\"").append(escapeJson(title)).append("\"");
        sb.append(",\"type\":\"").append(type == FormType.SIMPLE ? "form" : type == FormType.MODAL ? "modal" : "custom_form").append("\"");
        sb.append(",\"content\":\"\"");
        if (type == FormType.SIMPLE && !buttons.isEmpty()) {
            sb.append(",\"buttons\":[");
            for (int i = 0; i < buttons.size(); i++) {
                BedrockFormButton btn = buttons.get(i);
                if (i > 0) sb.append(",");
                sb.append("{\"text\":\"").append(escapeJson(btn.getText())).append("\"");
                if (btn.getIconPath() != null && !btn.getIconPath().isEmpty()) {
                    sb.append(",\"image\":{\"type\":\"path\",\"data\":\"").append(escapeJson(btn.getIconPath())).append("\"}");
                }
                sb.append("}");
            }
            sb.append("]");
        }
        sb.append("}");
        return sb.toString();
    }
    
    private String escapeJson(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r")
                    .replace("\t", "\\t");
    }
    
    public static class BedrockFormButton {
        private final String text;
        private final String iconPath;
        private final String actionType;
        private final String action;
        
        public BedrockFormButton(String text, String iconPath, String actionType, String action) {
            this.text = text;
            this.iconPath = iconPath;
            this.actionType = actionType;
            this.action = action;
        }
        
        public String getText() {
            return text;
        }
        
        public String getIconPath() {
            return iconPath;
        }
        
        public String getActionType() {
            return actionType;
        }
        
        public String getAction() {
            return action;
        }
    }
}