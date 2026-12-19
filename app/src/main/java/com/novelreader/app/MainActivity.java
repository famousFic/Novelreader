package com.novelreader.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

import java.io.File;
import java.util.List;

public class MainActivity extends Activity {

    private static final int REQ_OPEN = 1001;
    private static final int REQ_PERM = 1002;

    private TextView tvPath, tvStatus, tvPage, tvTitle;
    private EditText edContent;
    private ListView listView;
    private Button btnSource, btnPreview, btnLoad, btnPrev, btnNext, btnSave, btnAdd;

    private File currentFile;
    private List<NovelCore.Chapter> chapters;
    private int curPage = 0;          // 当前页(0基)，每页 100 章
    private int curIndex = -1;        // 当前选中章节在 chapters 中的下标
    private boolean dirty = false;    // 右侧内容是否被修改
    private boolean loading = false;  // 程序正在填充文本，避免触发 dirty

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
        askPermission();
        String last = Pref.get(this, "last", "");
        if (last.length() > 0 && new File(last).exists()) openFile(new File(last));
        else setStatus("请点“加载txt”选择小说文件", false);
    }

    /* ==================== 界面搭建（纯代码，不依赖设计器） ==================== */

    private void buildUi() {
        int pad = dp(8);
        ViewGroup root = new LinearLayout(this);
        ((LinearLayout) root).setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#1E1E1E"));

        // ---- 顶部：加载按钮 + 路径 + 状态 ----
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setPadding(pad, pad, pad, 0);
        top.setGravity(Gravity.CENTER_VERTICAL);

        btnLoad = barButton("加载txt", true);
        btnLoad.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { pickFile(); }
        });
        top.addView(btnLoad, lp(-2, -2));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        tvPath = new TextView(this);
        tvPath.setText("未选择");
        tvPath.setTextColor(Color.parseColor("#9CDCFE"));
        tvPath.setTextSize(12);
        tvPath.setSingleLine(true);
        tvPath.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        tvStatus = new TextView(this);
        tvStatus.setText("");
        tvStatus.setTextSize(12);
        tvStatus.setSingleLine(true);
        col.addView(tvPath, lp(-1, -2));
        col.addView(tvStatus, lp(-1, -2));
        top.addView(col, lp(-1, -2, 1));
        root.addView(top, lp(-1, -2));

        // ---- 中间：左列表 | 右编辑 ----
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.HORIZONTAL);
        mid.setPadding(pad, pad, pad, 0);
        mid.setWeightSum(3f);

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setBackgroundColor(Color.parseColor("#252526"));
        listView = new ListView(this);
        listView.setBackgroundColor(Color.parseColor("#252526"));
        listView.setCacheColorHint(Color.parseColor("#252526"));
        listView.setDivider(new android.graphics.drawable.ColorDrawable(Color.parseColor("#333333")));
        listView.setDividerHeight(1);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> p, View v, int pos, long id) {
                selectChapter(pos);
            }
        });
        LinearLayout pager = new LinearLayout(this);
        pager.setOrientation(LinearLayout.HORIZONTAL);
        pager.setGravity(Gravity.CENTER);
        btnPrev = barButton("上一页", false);
        btnNext = barButton("下一页", false);
        tvPage = new TextView(this);
        tvPage.setTextColor(Color.LTGRAY);
        tvPage.setTextSize(12);
        tvPage.setPadding(dp(8), 0, dp(8), 0);
        tvPage.setText("1/1");
        btnPrev.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { gotoPage(curPage - 1); }
        });
        btnNext.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { gotoPage(curPage + 1); }
        });
        pager.addView(btnPrev, lp(-2, -2));
        pager.addView(tvPage, lp(-2, -2));
        pager.addView(btnNext, lp(-2, -2));
        left.addView(pager, lp(-1, -2));
        left.addView(listView, lp(-1, -1, 1));
        mid.addView(left, lp(0, -1, 1f));

        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        btnSource = barButton("源文件", true);
        btnPreview = barButton("预览", false);
        tvTitle = new TextView(this);
        tvTitle.setTextColor(Color.parseColor("#DCDCDC"));
        tvTitle.setTextSize(13);
        tvTitle.setSingleLine(true);
        tvTitle.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        tvTitle.setPadding(dp(8), 0, dp(8), 0);
        btnSource.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { setMode(true); }
        });
        btnPreview.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (checkSaveFirst()) setMode(false);
            }
        });
        bar.addView(btnSource, lp(-2, -2));
        bar.addView(btnPreview, lp(-2, -2));
        bar.addView(tvTitle, lp(-1, -2, 1));
        right.addView(bar, lp(-1, -2));

        edContent = new EditText(this);
        edContent.setTextColor(Color.WHITE);
        edContent.setTextSize(18);
        edContent.setBackgroundColor(Color.parseColor("#1E1E1E"));
        edContent.setGravity(Gravity.TOP | Gravity.LEFT);
        edContent.setPadding(dp(8), dp(8), dp(8), dp(8));
        edContent.setVerticalScrollBarEnabled(true);
        edContent.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
        edContent.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        edContent.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(Editable s) {
                if (!loading) { dirty = true; clearStatus(); }
            }
        });
        right.addView(edContent, lp(-1, -1, 1));

        LinearLayout ops = new LinearLayout(this);
        ops.setOrientation(LinearLayout.HORIZONTAL);
        ops.setPadding(0, pad, 0, 0);
        btnSave = barButton("保存", true);
        btnAdd = barButton("新增章节", true);
        btnSave.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { saveCurrent(true); }
        });
        btnAdd.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { addChapter(); }
        });
        ops.addView(btnSave, lp(-2, -2));
        ops.addView(btnAdd, lp(-2, -2));
        ops.addView(new View(this), lp(-1, -2, 1));
        right.addView(ops, lp(-1, -2));

        mid.addView(right, lp(0, -1, 2f));
        root.addView(mid, lp(-1, -1, 1));
        setContentView(root);
        setMode(true);
    }

    private LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
    private LinearLayout.LayoutParams lp(int w, int h, float weight) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.weight = weight;
        return p;
    }

    private Button barButton(String text, boolean primary) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(12);
        b.setSingleLine(true);
        b.setPadding(dp(10), dp(4), dp(10), dp(4));
        b.setTextColor(Color.WHITE);
        b.setBackgroundColor(Color.parseColor(primary ? "#0E639C" : "#3A3D41"));
        b.setMinWidth(0);
        b.setMinHeight(0);
        return b;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    /* ==================== 文件加载 ==================== */

    private void askPermission() {
        if (Build.VERSION.SDK_INT >= 23) {
            if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{
                        Manifest.permission.READ_EXTERNAL_STORAGE,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_PERM);
            }
        }
    }

    /** 手动指定路径加载 txt：优先走系统文件选择器，也可直接输路径 */
    private void pickFile() {
        if (checkSaveFirst()) chooseByPathInput();
    }

    private void chooseByPathInput() {
        final EditText input = new EditText(this);
        input.setTextColor(Color.WHITE);
        input.setTextSize(14);
        input.setHint("/sdcard/Download/小说.txt");
        String last = Pref.get(this, "last", "");
        if (last.length() > 0) input.setText(last);
        new AlertDialog.Builder(this)
                .setTitle("输入 txt 完整路径")
                .setView(input)
                .setNegativeButton("浏览…", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) { openSystemPicker(); }
                })
                .setPositiveButton("确定", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        String p = input.getText().toString().trim().replace("\"", "");
                        File f = new File(p);
                        if (!f.exists() || !f.isFile()) { toast("文件不存在"); return; }
                        if (!p.toLowerCase().endsWith(".txt")) { toast("只支持 .txt 纯文本"); return; }
                        openFile(f);
                    }
                })
                .show();
    }

    private void openSystemPicker() {
        Intent it = new Intent(Intent.ACTION_GET_CONTENT);
        it.setType("text/plain");
        it.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(it, REQ_OPEN);
        } catch (Exception e) {
            toast("没有文件管理器，请手动输入完整路径");
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_OPEN && res == Activity.RESULT_OK && data != null && data.getData() != null) {
            try {
                String path = UriUtil.getPath(this, data.getData());
                if (path == null || !(new File(path).exists())) {
                    toast("无法取得真实路径，请改用“输入路径”");
                    return;
                }
                openFile(new File(path));
            } catch (Exception e) {
                toast("打开失败：" + e.getMessage());
            }
        }
    }

    private void openFile(File f) {
        try {
            String text = NovelCore.readFile(f);
            currentFile = f;
            chapters = NovelCore.parse(text);
            curPage = 0;
            curIndex = -1;
            dirty = false;
            Pref.set(this, "last", f.getAbsolutePath());
            tvPath.setText(f.getAbsolutePath());
            tvTitle.setText(chapters.size() + " 章");
            fillPage();
            setStatus("已加载 " + chapters.size() + " 章", false);
            if (chapters.size() == 0) {
                loading = true;
                edContent.setText(text);
                loading = false;
                toast("未找到“第XX章”行，按原文显示");
            }
        } catch (Exception e) {
            toast("读取失败：" + e.getMessage());
        }
    }

    /* ==================== 左列表与分页 ==================== */

    private void fillPage() {
        int total = chapters.size();
        int pages = NovelCore.pageCount(total);
        if (curPage < 0) curPage = 0;
        if (curPage > pages - 1) curPage = pages - 1;
        tvPage.setText((curPage + 1) + "/" + pages);
        btnPrev.setEnabled(curPage > 0);
        btnNext.setEnabled(curPage < pages - 1);
        int from = curPage * NovelCore.PAGE_SIZE;
        int to = Math.min(from + NovelCore.PAGE_SIZE, total);
        String[] nums = new String[to - from];
        for (int i = from; i < to; i++) nums[i - from] = String.valueOf(chapters.get(i).no);
        listView.setAdapter(new ArrayAdapter<String>(this,
                android.R.layout.simple_list_item_1, nums) {
            public View getView(int position, View cv, ViewGroup parent) {
                TextView t = (TextView) super.getView(position, cv, parent);
                t.setTextColor(Color.parseColor("#DCDCDC"));
                t.setTextSize(16);
                t.setGravity(Gravity.CENTER);
                t.setBackgroundColor(Color.parseColor(
                        (curPage * NovelCore.PAGE_SIZE + position) == curIndex ? "#094771" : "#252526"));
                return t;
            }
        });
    }

    private void gotoPage(int p) {
        if (p < 0) return;
        if (checkSaveFirst()) { curPage = p; fillPage(); }
    }

    private void selectChapter(int pos) {
        if (!checkSaveFirst()) { fillPage(); return; }
        int idx = curPage * NovelCore.PAGE_SIZE + pos;
        if (idx < 0 || idx >= chapters.size()) return;
        curIndex = idx;
        NovelCore.Chapter c = chapters.get(idx);
        loading = true;
        edContent.setText(c.content());
        edContent.setSelection(0);
        loading = false;
        dirty = false;
        tvTitle.setText("第" + c.no + "章");
        fillPage();
        clearStatus();
    }

    /* ==================== 保存 / 新增章节 ==================== */

    private boolean checkSaveFirst() {
        if (!dirty || currentFile == null) return true;
        final boolean[] done = new boolean[1];
        new AlertDialog.Builder(this)
                .setTitle("当前章节已修改")
                .setMessage("是否先保存到文件？")
                .setPositiveButton("保存", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        done[0] = saveCurrent(false);
                        synchronized (done) { done.notifyAll(); }
                    }
                })
                .setNegativeButton("不保存", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        dirty = false; done[0] = true;
                        synchronized (done) { done.notifyAll(); }
                    }
                })
                .setOnCancelListener(new android.content.DialogInterface.OnCancelListener() {
                    public void onCancel(android.content.DialogInterface d) {
                        done[0] = false;
                        synchronized (done) { done.notifyAll(); }
                    }
                })
                .show();
        synchronized (done) {
            while (!((Boolean) done[0]) && dirty) {
                try { done.wait(); } catch (InterruptedException e) { return false; }
            }
        }
        return true;
    }

    /** 保存当前正在编辑的章节：整篇重写，只替换本章内容，其余原样保留 */
    private boolean saveCurrent(boolean notify) {
        if (currentFile == null) { if (notify) toast("请先加载 txt 文件"); return false; }
        String txt = edContent.getText().toString();
        try {
            if (curIndex >= 0 && curIndex < chapters.size()) {
                String[] lines = txt.replace("\r\n", "\n").split("\n", -1);
                NovelCore.Chapter c = chapters.get(curIndex);
                c.title = lines[0].trim();
                c.body = lines.length > 1 ? txt.substring(lines[0].length() + 1) : "";
                NovelCore.writeFile(currentFile, NovelCore.rewrite(chapters));
            } else {
                NovelCore.writeFile(currentFile, txt);
            }
            dirty = false;
            setStatus("保存成功", true);
            return true;
        } catch (Exception e) {
            setStatus("保存失败", false);
            toast("保存失败：" + e.getMessage());
            return false;
        }
    }

    /** 新增章节：弹框输入章节名（如“第三十三章”），右侧空白，点保存追加到文件末尾 */
    private void addChapter() {
        if (currentFile == null) { toast("请先加载 txt 文件"); return; }
        if (!checkSaveFirst()) return;
        final EditText input = new EditText(this);
        input.setTextColor(Color.WHITE);
        input.setTextSize(16);
        input.setHint("第三十三章");
        int guess = chapters.size() + 1;
        input.setText("第" + cn(guess) + "章");
        input.setSelection(input.getText().length());
        new AlertDialog.Builder(this)
                .setTitle("新增章节（章节名独占一行）")
                .setView(input)
                .setPositiveButton("确定", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        String title = input.getText().toString().trim();
                        if (title.length() == 0) { toast("请输入章节名"); return; }
                        if (NovelCore.isChapterLine(title) == false) title = "第" + title + "章";
                        try {
                            NovelCore.appendFile(currentFile, NovelCore.buildAppend(title, ""));
                            chapters = NovelCore.parse(NovelCore.readFile(currentFile));
                            int no = NovelCore.chapterNumber(title);
                            curPage = NovelCore.pageOf(no > 0 ? no : chapters.size());
                            fillPage();
                            for (int i = 0; i < chapters.size(); i++) {
                                if (chapters.get(i).no == no || chapters.get(i).title.equals(title)) {
                                    curIndex = i;
                                    loading = true;
                                    edContent.setText(chapters.get(i).content());
                                    edContent.setSelection(chapters.get(i).content().length());
                                    loading = false;
                                    dirty = false;
                                    tvTitle.setText("第" + chapters.get(i).no + "章");
                                    fillPage();
                                    break;
                                }
                            }
                            setStatus("已新增，可直接在右侧写正文，点保存", true);
                        } catch (Exception e) {
                            toast("新增失败：" + e.getMessage());
                        }
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    /** 1..999 转中文数字，用于新增章节默认名 */
    private static String cn(int n) {
        if (n <= 0) return String.valueOf(n);
        if (n < 10) return new String[]{"零","一","二","三","四","五","六","七","八","九"}[n];
        if (n == 10) return "十";
        if (n < 20) return "十" + cn(n % 10);
        if (n < 100) {
            int a = n / 10, b = n % 10;
            return cn(a) + "十" + (b == 0 ? "" : cn(b));
        }
        if (n < 1000) {
            int a = n / 100, b = n % 100;
            if (b == 0) return cn(a) + "百";
            if (b < 10) return cn(a) + "百零" + cn(b);
            return cn(a) + "百" + cn(b);
        }
        return String.valueOf(n);
    }

    /* ==================== 源文件 / 预览 ==================== */

    private void setMode(boolean source) {
        btnSource.setBackgroundColor(Color.parseColor(source ? "#0E639C" : "#3A3D41"));
        btnPreview.setBackgroundColor(Color.parseColor(source ? "#3A3D41" : "#0E639C"));
        if (!source) {
            String t = edContent.getText().toString();
            String html = "<html><head><meta charset=\"utf-8\"/>"
                    + "<style>body{background:#1E1E1E;color:#FFFFFF;font-size:18px;line-height:1.8;"
                    + "font-family:sans-serif;padding:12px;margin:0;} "
                    + "h1,h2,h3,h4{color:#9CDCFE;} p{margin:0 0 10px 0;} "
                    + "img{max-width:100%;height:auto;}</style></head><body>"
                    + "<h3>" + escape(t.split("\n")[0]) + "</h3>"
                    + "<p>" + escape(t.replace("\n", "<br/>")) + "</p></body></html>";
            edContent.setInputType(android.text.InputType.TYPE_NULL);
            edContent.setText(android.text.Html.fromHtml(html));
            edContent.setMovementMethod(android.text.ScrollBarStyle.insideOverlay != 0
                    ? new android.text.method.ScrollingMovementMethod() : null);
            edContent.setEnabled(false);
        } else {
            edContent.setEnabled(true);
            edContent.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                    | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            edContent.setMovementMethod(null);
            if (curIndex >= 0 && curIndex < chapters.size()) {
                loading = true;
                edContent.setText(chapters.get(curIndex).content());
                loading = false;
            }
        }
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private void setStatus(String msg, boolean ok) {
        tvStatus.setText(msg);
        tvStatus.setTextColor(ok ? Color.parseColor("#4EC94E") : Color.parseColor("#9CDCFE"));
        handler.removeCallbacks(hideStatus);
        if (ok) handler.postDelayed(hideStatus, 2500);
    }

    private void clearStatus() { if (tvStatus.getText().length() > 0) tvStatus.setText(""); }

    private final android.os.Handler handler = new android.os.Handler();
    private final Runnable hideStatus = new Runnable() {
        public void run() { tvStatus.setText(""); }
    };

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onBackPressed() {
        if (dirty) { checkSaveFirst(); fillPage(); }
        else super.onBackPressed();
    }

    /** 退出前把最后修改落盘一次 */
    @Override
    protected void onPause() {
        super.onPause();
        if (dirty) saveCurrent(false);
    }
}
