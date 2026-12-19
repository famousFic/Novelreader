import novel.NovelCore; import java.util.*; import java.io.*;
public class Test{
  static int pass=0,fail=0;
  static void ck(String n,Object a,Object e){ if(String.valueOf(a).equals(String.valueOf(e))){pass++;System.out.println("PASS "+n);} else {fail++;System.out.println("FAIL "+n+" got="+a+" want="+e);} }
  public static void main(String[] a) throws Exception{
    ck("chNum 33",NovelCore.chapterNumber("第三十三章 风起"),33);
    ck("chNum 7",NovelCore.chapterNumber("第七章"),7);
    ck("chNum 105",NovelCore.chapterNumber("第一百零五章 决战"),105);
    ck("chNum arabic",NovelCore.chapterNumber("第12章"),12);
    ck("isCh",NovelCore.isChapterLine("第三十三章 风起"),true);
    ck("isCh space",NovelCore.isChapterLine("  第 三 章 "),true);
    ck("notCh",NovelCore.isChapterLine("他走了出去。"),false);
    ck("notCh2",NovelCore.isChapterLine("第一章内容混在一行"),true);
    String txt="第一张三\n内容AAA\n第二张\n不对\n\n第三十三章 风起\n新内容XYZ\n";
    txt=txt.replace("第一张三","第一章").replace("第二张","第二章");
    List<NovelCore.Chapter> cs=NovelCore.parse(txt);
    ck("count",cs.size(),3);
    ck("no3",cs.get(2).no,3);
    ck("body3",cs.get(2).body.contains("新内容XYZ"),true);
    ck("title1",cs.get(0).title,"第一章");
    ck("pageCount 100",NovelCore.pageCount(100),1);
    ck("pageCount 101",NovelCore.pageCount(101),2);
    ck("pageCount 233",NovelCore.pageCount(233),3);
    ck("pageOf 33",NovelCore.pageOf(33),0);
    ck("pageOf 100",NovelCore.pageOf(100),0);
    ck("pageOf 101",NovelCore.pageOf(101),1);
    StringBuilder big=new StringBuilder();
    for(int i=1;i<=105;i++) big.append("第").append(i).append("章 标题").append("\n正文").append(i).append("\n");
    List<NovelCore.Chapter> big2=NovelCore.parse(big.toString());
    ck("big count",big2.size(),105);
    ck("big last",big2.get(104).title,"第105章 标题");
    ck("append",NovelCore.buildAppend("第三十三章","abc"),"第三十三章\nabc\n");
    String rw=NovelCore.rewrite(cs);
    ck("rewrite roundtrip",NovelCore.parse(rw).size(),3);
    File tmp=File.createTempFile("n","txt"); try(OutputStreamWriter w=new OutputStreamWriter(new FileOutputStream(tmp),"UTF-8")){ w.write("\uFEFF第三章\n你好\n"); }
    ck("bom read",NovelCore.readFile(tmp).startsWith("第三章"),true);
    System.out.println("\npass="+pass+" fail="+fail);
  }
}
