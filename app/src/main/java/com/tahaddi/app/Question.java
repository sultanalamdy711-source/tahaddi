package com.tahaddi.app;

import java.util.ArrayList;
import java.util.List;

public class Question {
    public static final int CHOICE = 0, TRUEFALSE = 1, FILL = 2, TEXT = 3, ORDER = 4;

    public String uid;          // worldId:id
    public String worldId;
    public int type;
    public int difficulty = 3;  // 1..5
    public String topic = "";
    public String question = "";
    public String explanation = "";
    public String reference = "";
    public boolean disputed;

    public List<String> options = new ArrayList<>();
    public int answerIndex;
    public boolean answerBool;
    public List<String> accepted = new ArrayList<>();
    public List<String> items = new ArrayList<>();
}
