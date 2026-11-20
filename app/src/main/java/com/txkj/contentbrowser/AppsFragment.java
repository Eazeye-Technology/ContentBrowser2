package com.txkj.contentbrowser;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.dseink.DualScreenConstant;
import com.dseink.EinkUtils;
import com.foobnix.dao2.FileMeta;
import com.foobnix.model.AppData;
import com.foobnix.model.SimpleMeta;
import com.getdirectory.DirectoryFragment2;
import com.txkj.contentbrowser2.R;
import com.txkj.contentbrowser2.activity.MainActivity2;
import com.txkj.contentbrowser2.activity.MainActivity6;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import dev.dworks.apps.anexplorer.provider.AppsProviderMy;

public class AppsFragment extends Fragment {
    public final static boolean USE_LOCALSEND_SHOW = true;
    private final static boolean TEST_EMPTY = false;
    private final static boolean SHOW_SYSTEM_APP = false;

    private final static String STR_NO_ITEMS = "No apps here yet";//"No items.";
    private final static String STR_LOADING = "Loading...";

    private List<FileMeta> pageList;
//    private List<Bitmap> iconList;
    private GridView recyclerView;
    private LibraryGridAdapter3 bookGridAdapter;
    private TextView tvEmpty1, tvEmpty2;
    private ImageView ivEmpty1;
    private View progressLoading1, loadingContent1;
    private LinearLayout llEmpty1;

    private ExecutorService newFixedThreadPool;

    public void showPopupMenuNoteFragment2(View view) {
        PopupMenu popupMenu = new PopupMenu(getActivity(), view);
        popupMenu.getMenuInflater().inflate(R.menu.popup_menu_apps, popupMenu.getMenu());
        Menu menu = popupMenu.getMenu();
        if (false) {
            MenuItem appapps = menu.findItem(R.id.appapps);
            appapps.setEnabled(true);
            appapps.setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener() {
                @Override
                public boolean onMenuItemClick(@NonNull MenuItem menuItem) {
                    try {
                        Intent intent = new Intent(Intent.ACTION_ALL_APPS);
                        startActivity(intent);
                    } catch (Throwable eee) {
                        eee.printStackTrace();
                    }
                    return true;
                }
            });
        }
        MenuItem autoupdate = menu.findItem(R.id.autoupdate);
        autoupdate.setEnabled(true);
        autoupdate.setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener() {
            @Override
            public boolean onMenuItemClick(@NonNull MenuItem menuItem) {
                if (getActivity() instanceof MainActivity2) {
                    ((MainActivity2) getActivity()).checkVersion(true);
                } else if (getActivity() instanceof MainActivity6) {
                    ((MainActivity6) getActivity()).checkVersion(true);
                }
                return true;
            }
        });
        MenuItem resetguide = menu.findItem(R.id.resetguide);
        resetguide.setEnabled(true);
        resetguide.setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener() {
            @Override
            public boolean onMenuItemClick(@NonNull MenuItem menuItem) {
                HomeRightFragment.setHomeGuideAccept(getActivity(), false);

                try {
                    if (getActivity() instanceof MainActivity6) {
                        ((MainActivity6) getActivity()).mHomeFragment62.mHomeFragmentRight.showGuide();
                        ((MainActivity6) getActivity()).mHomeFragment62.showHomeRight();
                    }
                } catch (Throwable eee) {
                    eee.printStackTrace();
                }
                return false;
            }
        });

        MenuItem choosefile = menu.findItem(R.id.choosefile);
        choosefile.setEnabled(true);
        choosefile.setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener() {
            @Override
            public boolean onMenuItemClick(@NonNull MenuItem menuItem) {
                chooseFile();
                return true;
            }
        });
        MenuItem opennote = menu.findItem(R.id.opennote);
        opennote.setEnabled(true);
        opennote.setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener() {
            @Override
            public boolean onMenuItemClick(@NonNull MenuItem menuItem) {
                openNote();
                return true;
            }
        });
        MenuItem openbrowser = menu.findItem(R.id.openbrowser);
        openbrowser.setEnabled(true);
        openbrowser.setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener() {
            @Override
            public boolean onMenuItemClick(@NonNull MenuItem menuItem) {
                openbrowser();
                return true;
            }
        });
        MenuItem displayTool = menu.findItem(R.id.displayTool);
        displayTool.setChecked(!EinkUtils.getRightScreen(getActivity()));
        displayTool.setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener() {
            @Override
            public boolean onMenuItemClick(@NonNull MenuItem menuItem) {
                boolean isRightScreen = !EinkUtils.getRightScreen(getActivity());
                EinkUtils.setRightScreen(getActivity(), isRightScreen);
                displayTool.setChecked(!EinkUtils.getRightScreen(getActivity()));

                try {
                    if (getActivity() instanceof MainActivity6) {
                        if (((MainActivity6) getActivity()).mHomeFragment61 != null) {
                            ((MainActivity6) getActivity()).mHomeFragment61.toggleViewOrder(isRightScreen);
                        }
                        if (((MainActivity6) getActivity()).mHomeFragment62 != null) {
                            ((MainActivity6) getActivity()).mHomeFragment62.toggleViewOrder(isRightScreen);
                        }
                    }
                } catch (Throwable eee) {
                    eee.printStackTrace();
                }

                return false;
            }
        });

        popupMenu.show();
    }
    //private boolean isRightScreen = true;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        newFixedThreadPool = Executors.newFixedThreadPool(6);

        View view = inflater.inflate(R.layout.fragment_apps, container, false);
        if (false) {
            List<AppsProviderMy.MyResult> results = AppsProviderMy.getUserApps(getContext(), true);
        }

        pageList = new ArrayList<FileMeta>();
//        iconList = new ArrayList<Bitmap>();
//        for (int i = 0; i < 20; ++i) {
//            FileMeta m = new FileMeta();
//            m.setTitle("page " + i);
//            pageList.add(m);
//        }
        recyclerView = (GridView) view.findViewById(R.id.bookgridview);
        recyclerView.setSelector(new ColorDrawable(Color.TRANSPARENT));
        //recyclerView.setBackgroundColor(Color.WHITE);
        bookGridAdapter = new LibraryGridAdapter3(this.getContext(), pageList);
        recyclerView.setAdapter(bookGridAdapter);
        tvEmpty1 = view.findViewById(R.id.tvEmpty1);
        tvEmpty1.setText(STR_LOADING);
        tvEmpty2 = view.findViewById(R.id.tvEmpty2);
        ivEmpty1 = view.findViewById(R.id.ivEmpty1);

        progressLoading1 = view.findViewById(R.id.progressLoading1);
        loadingContent1 = view.findViewById(R.id.loadingContent1);
        progressLoading1.setVisibility(View.VISIBLE);
        loadingContent1.setVisibility(View.GONE);

        llEmpty1 = (LinearLayout) view.findViewById(R.id.llEmpty1);
        recyclerView.setEmptyView(llEmpty1);
        recyclerView.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> adapterView, View view, int i, long l) {
                Runnable removeOperate = new Runnable() {
                    @Override
                    public void run() {
                        FileMeta meta = pageList.get(i);
                        if (meta != null && !meta.isInner) {
                            String packageName = meta.getPath();
                            if (packageName != null) {
                                if (true) {
                                    Uri packageURI = Uri.parse("package:" + packageName);
                                    Intent uninstallIntent = new Intent(Intent.ACTION_DELETE, packageURI);
                                    uninstallIntent.putExtra(Intent.EXTRA_RETURN_RESULT, true);
                                    startActivityForResult(uninstallIntent, UNINSTALL_REQUEST_CODE);
                                    //startActivity(uninstallIntent);
                                } else {
                                    Intent intent = new Intent(Intent.ACTION_UNINSTALL_PACKAGE);
                                    intent.setData(Uri.parse("package:" + packageName));
                                    intent.putExtra(Intent.EXTRA_RETURN_RESULT, true);
                                    startActivityForResult(intent, UNINSTALL_REQUEST_CODE);
                                    //startActivity(intent);
                                }
                            }
                        }
                    }
                };
                if (false) {
                    AlertDialog.Builder ad = new AlertDialog.Builder(getActivity());
                    ad.setTitle("Remove this app");
                    ad.setMessage("Are you sure ?");
                    ad.setCancelable(false);
                    ad.setPositiveButton("Yes", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialogInterface, int which) {
                            removeOperate.run();
                        }
                    });
                    ad.setNegativeButton("No", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialogInterface, int which) {

                        }
                    });
                    AlertDialog alertDialog = ad.create();
                    alertDialog.show();
                    EinkUtils.centerToRightScreen(getActivity(), alertDialog);
                } else {
                    removeOperate.run();
                }
                return true;
            }
        });
        recyclerView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                openDocument(pageList.get(position));
                //int bookType = bookInfoList.get(position).getBookType();
//                int pageIdx = position;
//                Intent intent = new Intent(BookListActivity.this, BookActivity.class);
//                intent.setData(((FastFile)files.get(pageIdx)).getUri());
//                startActivity(intent);

//                try {
//
//                    Intent intent = new Intent();
////                    intent.setAction(android.content.Intent.ACTION_VIEW);
//                    if (false) {
//                        intent.setClassName("com.txkj.pdfreader",
//                                "org.ebookdroid.ui.viewer.VerticalViewActivity");
//                    } else {
//                        intent.setClassName("com.txkj.readingapp",
//                                "org.ebookdroid.ui.viewer.VerticalViewActivity");
//                    }
//                    FileMeta meta = pageList.get(position);
//                    AppData.get().addRecent(new SimpleMeta(meta.getPath(), System.currentTimeMillis()));
//
//                    File file = new File(meta.getPath());
//                    intent.setData(Uri.fromFile(file));
//                    //https://blog.csdn.net/kaiyuanheshang/article/details/49740489
//                    intent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
//
//                    startActivity(intent);
//                } catch (ActivityNotFoundException e) {
//                    e.printStackTrace();
//                } catch (Throwable eee) {
//                    eee.printStackTrace();
//                }
            }
        });

        GetBookListTask task = new GetBookListTask(null);
        if (android.os.Build.VERSION.SDK_INT < 11) {
            task.execute();
        } else {
            task.executeOnExecutor(newFixedThreadPool);
        }
        return view;
    }

    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
    }

    public class GetBookListTask extends AsyncTask<Void, Void, Void> {
        List<FileMeta> fileMetas = new ArrayList<>();
//        List<Bitmap> icons = new ArrayList<>();
        private String mText = null;

        public GetBookListTask(String text) {
            this.mText = text;
        }

        @Override
        protected Void doInBackground(Void... objects) {
            List<AppsProviderMy.MyResult> results = new ArrayList<>();
            Comparator<AppsProviderMy.MyResult> comparator = new Comparator<AppsProviderMy.MyResult>() {
                @Override
                public int compare(AppsProviderMy.MyResult t1, AppsProviderMy.MyResult t2) {
                    String n1 = "";
                    String n2 = "";
                    if (t1 != null && t1.displayName != null) {
                        n1 = t1.displayName;
                    }
                    if (t2 != null && t2.displayName != null) {
                        n2 = t2.displayName;
                    }
                    return n1.compareTo(n2);
                }
            };
            List<AppsProviderMy.MyResult> resultsSystem = AppsProviderMy.getUserApps(getContext(), false);
            List<AppsProviderMy.MyResult> resultsUser = AppsProviderMy.getUserApps(getContext(), true);
            Collections.sort(resultsSystem, comparator);
            Collections.sort(resultsUser, comparator);
            if (SHOW_SYSTEM_APP) {
                results.addAll(resultsSystem);
            } else {
                if (USE_LOCALSEND_SHOW) {
                    for (AppsProviderMy.MyResult result : resultsSystem) {
                        if (result != null &&
//                                result.displayName != null &&
//                                result.displayName.equals("LocalSend")
                                result.packageName != null &&
                                (result.packageName.equals("org.localsend.localsend_app") ||
                                        result.packageName.equals("net.slions.fulguris.full.download"))
                        ) {
                            result.isInner = true;
                            results.add(result);
                        }
                    }
                }
            }
            results.addAll(resultsUser);

            if (TEST_EMPTY) {
                results.clear();
            }

            for (AppsProviderMy.MyResult item : results) {
                if (item != null) {
                    if (this.mText == null || this.mText.length() == 0 ||
                            (this.mText != null &&
                                    item.displayName != null &&
                                    item.displayName.toLowerCase().contains(this.mText.toLowerCase()))) {
                        //show
                    } else {
                        continue;//skip
                    }
                    FileMeta meta = new FileMeta();
                    meta.setPathTxt(item.displayName);
                    meta.setTitle(item.path);
                    meta.setPath(item.packageName);
                    Bitmap result = null;
                    Drawable drawable = loadPackagePathIcon(getActivity(),
                            item.path,
                            MIME_TYPE_APK);
                    if (drawable instanceof BitmapDrawable) {
                        result = ((BitmapDrawable) drawable).getBitmap();
                    } else if (drawable != null) {
                        result = drawableToBitmap(drawable);
                    }
//                    icons.add(result);
                    meta.setTempBitmap(result);
                    meta.isInner = item.isInner;
                    fileMetas.add(meta);
                }
            }
            return null;
        }

        @Override
        protected void onPostExecute(Void result_) {
            super.onPostExecute(result_);

            pageList.clear();
            pageList.addAll(fileMetas);
            bookGridAdapter.notifyDataSetChanged();
            tvEmpty1.setText(STR_NO_ITEMS);
            progressLoading1.setVisibility(View.GONE);
            loadingContent1.setVisibility(View.VISIBLE);

            updateSearchEmpty();
        }
    }

    private void openDocument(FileMeta doc) {
        if (doc == null) {
            return;
        }
        Intent intent = getActivity().getPackageManager().getLaunchIntentForPackage(doc.getPath());
        if (intent != null) {
            if (isIntentAvailable(getActivity(), intent)) {
                getActivity().startActivity(intent);
            }
        }
    }

    public static boolean isIntentAvailable(Context context, Intent intent) {
        final PackageManager packageManager = context.getPackageManager();
        List<ResolveInfo> list =
                packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY);
        return list != null && list.size() > 0;
    }



    public static Drawable loadPackagePathIcon(Context context, String path, String mimeType){
        int icon = R.drawable.ic_app_name; //default icon
        if (path != null && context != null) {
            final PackageManager pm = context.getPackageManager();
            try {
                final PackageInfo packageInfo = pm.getPackageArchiveInfo(path, PackageManager.GET_ACTIVITIES);
                if (packageInfo != null) {
                    packageInfo.applicationInfo.sourceDir = packageInfo.applicationInfo.publicSourceDir = path;
                    // know issue with nine patch image instead of drawable
                    if (hasOreo()){
                        return new BitmapDrawable(context.getResources(), getAppIcon(pm, packageInfo.packageName));
                    } else {
                        return pm.getApplicationIcon(packageInfo.applicationInfo);
                    }
                }
            } catch (Exception e) {
                return ContextCompat.getDrawable(context, icon);
            }
        } else {
            if (context != null) {
                return ContextCompat.getDrawable(context, icon);
            }
        }
        return null;
    }


    @RequiresApi(api = Build.VERSION_CODES.O)
    public static Bitmap getAppIcon(PackageManager mPackageManager, String packageName) {
        try {
            Drawable drawable = mPackageManager.getApplicationIcon(packageName);
            if (drawable instanceof BitmapDrawable) {
                return ((BitmapDrawable) drawable).getBitmap();
            } else if (drawable instanceof AdaptiveIconDrawable) {
                return drawableToBitmap(drawable);
            }
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
        }

        return null;
    }

    private static Bitmap drawableToBitmap(Drawable drawable) {
        Bitmap bitmap = Bitmap.createBitmap(drawable.getIntrinsicWidth(), drawable.getIntrinsicHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        drawable.setBounds(0, 0, canvas.getWidth(), canvas.getHeight());
        drawable.draw(canvas);
        return bitmap;
    }

    public static boolean hasOreo() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O;
    }
    public static final String MIME_TYPE_APK = "application/vnd.android.package-archive";

    private String mText;
    public void setSearch(String text) {
//        String oldText = this.mText;
//        this.mText = text;
//        if (this.mText != null && text != null && this.mText.length() > 0 && oldText.equals(text)) {
//            //skip;
//            return;
//        }
        this.mText = text;
        if (text != null) {
            GetBookListTask task = new GetBookListTask(text);
            if (android.os.Build.VERSION.SDK_INT < 11) {
                task.execute();
            } else {
                task.executeOnExecutor(newFixedThreadPool);
            }
        }
    }

    private void updateSearchEmpty() {
        if (mText != null && mText.length() > 0) {
            ivEmpty1.setImageResource(R.drawable.glyphicons_28_search);
            tvEmpty1.setText("No results");
            tvEmpty2.setText("We couldn’t find any results for that. Check your spelling or try a different search term.");
        } else {
            //ivEmpty1.setImageResource(R.drawable.ic_baseline_folder_copy_24);
            ivEmpty1.setImageResource(R.drawable.apps_empty_icon);
            //tvEmpty1.setText("Nothing here yet");
            tvEmpty1.setText("No apps here yet");
            //tvEmpty2.setText("This space is empty. Add files to get started—drag and drop files, upload from device, or create a new one.");
            tvEmpty2.setText("Download apps to get started—upload from device, or browse the store to install apps.");
        }
    }

    private final static int UNINSTALL_REQUEST_CODE = 1001;
    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == UNINSTALL_REQUEST_CODE) {
            GetBookListTask task = new GetBookListTask(null);
            if (android.os.Build.VERSION.SDK_INT < 11) {
                task.execute();
            } else {
                task.executeOnExecutor(newFixedThreadPool);
            }
        }
    }





















    private void chooseFile() {
        Intent intent = new Intent();
        intent.setClassName("com.txkj.readingapp",
                "com.foobnix.ui2.MainTabs2");
//        intent.putExtra("EXTRA_PAGE_NUMBER", 1); //TAB 1 (index from zero) is Folder
        intent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.putExtra(DualScreenConstant.EXTRA_LAUNCH_SCREEN,
                DualScreenConstant.EXTRA_LAUNCH_SCREEN_PANEL_A);
        startActivity(intent);
    }

    private void openNote() {
        try {
            Intent intent = new Intent();
//                    intent.setAction(android.content.Intent.ACTION_VIEW);
            if (false) {
                intent.setClassName("com.txkj.notemobile2",
                        "com.txkj.notemobile2.BookListActivity");
            } else if (false) {
                intent.setClassName("com.txkj.notemobile",//"online.xournal.mobile",
                        "com.txkj.notemobile.MainActivity");//"online.xournal.mobile.MainActivity");
            } else {
                intent.setClassName("com.txkj.drawingapp",
                        "com.txkj.notemobile2.BookListActivity");
                DualScreenConstant.launchFull(intent, true, false);
            }

//            intent.putExtra("APP_OPEN", "NEW");

            //https://blog.csdn.net/kaiyuanheshang/article/details/49740489
            intent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);

            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            e.printStackTrace();
        }
    }
    private void openbrowser() {
        try {
            //Intent intent = new Intent(Intent.ACTION_MAIN);
            String url = "http://www.google.com";
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            //Intent chooser = Intent.createChooser(intent, "Choose browser");
            //startActivity(chooser);
            //intent.addCategory(Intent.CATEGORY_APP_BROWSER);
            startActivity(intent);
        } catch (Throwable e) {
            e.printStackTrace();
        }
    }
}