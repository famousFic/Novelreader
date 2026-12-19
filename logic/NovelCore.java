package novel;
import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

public class NovelCore {
    public static final int PAGE_SIZE = 100;
    static final String CHAPTER_RE = "^\\s*第\\s*[0-9零一二三四五六七八九十百千万两]+\\s*[章回节篇]\\s*.*$";

    public static class Chapter { public int no; public String title; public String body; public int start, end; }

    public static boolean isChapterLine(String s){ return s!=null && s.matches(CHAPTER_RE); }

    public static int chapterNumber(String title){
        String t = title.replaceAll("^\\s*第\\s*","");
        int i=0; while(i<t.length() && t.charAt(i)>='0'&&t.charAt(i)<='9') i++;
        if(i>0) return Integer.parseInt(t.substring(0,i));
        String num=t.replaceAll("([章回节篇]).*$","");
        return cn2int(num);
    }
    static int cn2int(String s){
        if(s==null||s.isEmpty()) return -1;
        Map<Character,Integer> d=new HashMap<>();
        d.put('零',0);d.put('一',1);d.put('二',2);d.put('三',3);d.put('四',4);d.put('五',5);
        d.put('六',6);d.put('七',7);d.put('八',8);d.put('九',9);d.put('两',2);
        int total=0,section=0,number=0;
        for(char c: s.toCharArray()){
            Integer v=d.get(c);
            if(v!=null) number=v;
            else if(c=='十'){ section+=(number==0?1:number)*10; number=0; }
            else if(c=='百'){ section+=(number==0?1:number)*100; number=0; }
            else if(c=='千'){ section+=(number==0?1:number)*1000; number=0; }
            else if(c=='万'){ total+=(section+number)*10000; section=0; number=0; }
        }
        return total+section+number;
    }

    public static List<Chapter> parse(String text){
        List<Chapter> list=new ArrayList<>();
        String[] lines=text.replace("\r\n","\n").replace("\r","\n").split("\n",-1);
        int pos=0, idx=0; Chapter cur=null;
        for(String line: lines){
            int len=line.length()+1;
            if(isChapterLine(line)){
                cur=new Chapter(); cur.no=++idx; cur.title=line.trim(); cur.body="";
                cur.start=pos; cur.end=pos+len; list.add(cur);
            } else if(cur!=null){
                cur.body+=line+"\n"; cur.end=pos+len;
            }
            pos+=len;
        }
        return list;
    }
    public static int pageCount(int n){ return Math.max(1,(n+PAGE_SIZE-1)/PAGE_SIZE); }
    public static int pageOf(int chapterNo1Based){ return (chapterNo1Based-1)/PAGE_SIZE; }
    public static String buildAppend(String title,String body){
        StringBuilder sb=new StringBuilder();
        sb.append(title.trim()).append("\n").append(body==null?"":body.replace("\r\n","\n"));
        if(sb.length()>0 && sb.charAt(sb.length()-1)!='\n') sb.append("\n");
        return sb.toString();
    }
    public static String rewrite(List<Chapter> cs){
        StringBuilder sb=new StringBuilder();
        for(Chapter c: cs){ sb.append(c.title).append("\n").append(c.body); if(!c.body.endsWith("\n")) sb.append("\n"); }
        return sb.toString();
    }
    public static String readFile(File f) throws IOException {
        byte[] b=Files.readAllBytes(f.toPath());
        if(b.length>=3 && (b[0]&0xFF)==0xEF&&(b[1]&0xFF)==0xBB&&(b[2]&0xFF)==0xBF) return new String(b,3,b.length-3,"UTF-8");
        try{ return new String(b,"UTF-8"); }catch(Exception e){ return new String(b,"GBK"); }
    }
}
