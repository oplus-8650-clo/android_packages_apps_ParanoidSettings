/**
 * Copyright (C) 2022-2025 crDroid Android Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package co.aospa.settings.display;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.UserHandle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.internal.util.crdroid.cutout.CutoutFullscreenController;
import com.android.settings.R;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class DisplayCutoutForceFullscreenFragment extends Fragment {
    private final AppsAdapter mAdapter = new AppsAdapter();
    private CutoutFullscreenController mController;
    private ExecutorService mLoader;

    public DisplayCutoutForceFullscreenFragment() {
        super(R.layout.cutout_force_fullscreen_layout);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        Context context = requireContext();
        mController = DisplayCutoutForceFullscreenPreferenceController.getController(context);
        RecyclerView list = view.findViewById(R.id.user_list_view);
        list.setLayoutManager(new LinearLayoutManager(context));
        list.setAdapter(mAdapter);

        PackageManager packageManager = context.getPackageManager();
        mLoader = Executors.newSingleThreadExecutor();
        mLoader.execute(() -> {
            List<App> apps = loadApps(packageManager);
            context.getMainExecutor().execute(() -> {
                if (getView() != view) {
                    return;
                }
                mAdapter.mApps = apps;
                mAdapter.notifyDataSetChanged();
                view.findViewById(R.id.cutout_loading).setVisibility(View.GONE);
                view.findViewById(R.id.cutout_empty).setVisibility(
                        apps.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }

    @Override
    public void onDestroyView() {
        mLoader.shutdownNow();
        getView().<RecyclerView>findViewById(R.id.user_list_view).setAdapter(null);
        mAdapter.mApps = Collections.emptyList();
        super.onDestroyView();
    }

    private static List<App> loadApps(PackageManager packageManager) {
        Intent launcher = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        Set<String> seen = new HashSet<>();
        List<App> apps = new ArrayList<>();
        for (ResolveInfo result : packageManager.queryIntentActivities(launcher, 0)) {
            if (Thread.currentThread().isInterrupted()) {
                return Collections.emptyList();
            }
            String packageName = result.activityInfo.packageName;
            if (packageName.equals("com.android.settings") || !seen.add(packageName)) {
                continue;
            }
            apps.add(new App(packageName,
                    result.activityInfo.applicationInfo.loadLabel(packageManager).toString(),
                    result));
        }
        Collator collator = Collator.getInstance();
        apps.sort((a, b) -> collator.compare(a.label(), b.label()));
        return apps;
    }

    private record App(String packageName, String label, ResolveInfo info) {}

    private class AppsAdapter extends RecyclerView.Adapter<ViewHolder> {
        private List<App> mApps = Collections.emptyList();

        @Override
        public int getItemCount() {
            return mApps.size();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new ViewHolder(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.cutout_force_fullscreen_list_item, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            App app = mApps.get(position);
            Context context = holder.itemView.getContext();
            int userId = UserHandle.myUserId();
            holder.boundApp = app;
            holder.title.setText(app.label());
            holder.icon.setImageDrawable(null);
            holder.cancelIconLoad();
            holder.iconLoad = mLoader.submit(() -> {
                Drawable icon = app.info().loadIcon(context.getPackageManager());
                context.getMainExecutor().execute(() -> {
                    if (holder.boundApp == app && getView() != null) {
                        holder.icon.setImageDrawable(icon);
                    }
                });
            });

            holder.state.setContentDescription(app.label());
            holder.state.setOnCheckedChangeListener(null);
            holder.state.setChecked(mController.shouldForceCutoutFullscreen(app.packageName(),
                    userId));
            holder.state.setEnabled(mController.isSupported());
            holder.state.setOnClickListener(v -> {
                boolean enabled = holder.state.isChecked();
                if (!mController.setForceCutoutFullscreen(app.packageName(), userId, enabled)) {
                    holder.state.setChecked(!enabled);
                    Toast.makeText(context, R.string.display_cutout_force_fullscreen_save_failed,
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                context.getSystemService(ActivityManager.class).forceStopPackage(app.packageName());
            });
        }

        @Override
        public void onViewRecycled(@NonNull ViewHolder holder) {
            holder.boundApp = null;
            holder.cancelIconLoad();
        }
    }

    private static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final ImageView icon;
        final MaterialSwitch state;
        App boundApp;
        Future<?> iconLoad;

        void cancelIconLoad() {
            if (iconLoad != null) {
                iconLoad.cancel(false);
                iconLoad = null;
            }
        }

        ViewHolder(View view) {
            super(view);
            title = view.findViewById(R.id.app_name);
            icon = view.findViewById(R.id.app_icon);
            state = view.findViewById(R.id.state);
            view.setOnClickListener(v -> {
                if (state.isEnabled()) {
                    state.performClick();
                }
            });
        }
    }
}
