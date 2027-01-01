package dev.sculk.analyzer;
final class ResearchProgress {
    static final int SCAN=1,SAMPLE=2,VIBRATION=4,NETWORK=8,CONTAINMENT=16,ALL=31;
    static final int[] REQUIREMENTS={0,SCAN,SAMPLE,VIBRATION,NETWORK,CONTAINMENT,ALL};
    static boolean unlocked(int flags,int chapter){return chapter>=0&&chapter<REQUIREMENTS.length&&(flags&REQUIREMENTS[chapter])==REQUIREMENTS[chapter];}
    static int legacy(String key){
        return switch(key){
            case "journal.sculk_analyzer.reading" -> SCAN;
            case "microscope.sculk_analyzer.entry" -> SAMPLE;
            case "research.sculk_analyzer.report.vibration" -> VIBRATION;
            case "network.sculk_analyzer.report" -> NETWORK;
            case "research.sculk_analyzer.report.containment" -> CONTAINMENT;
            default -> 0;
        };
    }
    static int category(String key) {
        if(key.startsWith("archive.sculk_analyzer.record."))return 3;
        if(key.equals("journal.sculk_analyzer.note"))return 0;
        if(key.equals("microscope.sculk_analyzer.entry"))return 1;
        return 2;
    }
    private ResearchProgress(){}
}
