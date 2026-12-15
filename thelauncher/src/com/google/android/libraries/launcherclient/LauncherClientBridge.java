package com.google.android.libraries.launcherclient;

import android.content.ComponentName;
import android.content.ServiceConnection;
import android.os.IBinder;
import android.os.RemoteException;

import amirz.aidlbridge.IBridge;
import amirz.aidlbridge.IBridgeCallback;
import app.thelauncher.FeedBridge;

public class LauncherClientBridge extends IBridgeCallback.Stub implements ServiceConnection {
    private static final String INTERFACE_DESCRIPTOR = "amirz.aidlbridge.IBridge";

    private final BaseClientService mClientService;
    private final int mFlags;
    private ComponentName mConnectionName;

    public LauncherClientBridge(BaseClientService launcherClientService, int flags) {
        mClientService = launcherClientService;
        mFlags = flags;
    }

    @Override
    public void onServiceConnected(ComponentName name, IBinder service) {
        try {
            if (INTERFACE_DESCRIPTOR.equals(service.getInterfaceDescriptor())) {
                IBridge bridge = IBridge.Stub.asInterface(service);
                try {
                    // The companion's link to the Google app must carry priority. Bound with
                    // "waive priority", Android treats the Google app as idle and freezes it, and
                    // a frozen Google app ignores the swipe until it is force stopped.
                    int flags = (mFlags & ~android.content.Context.BIND_WAIVE_PRIORITY)
                            | android.content.Context.BIND_IMPORTANT;
                    bridge.bindService(this, flags);
                } catch (RemoteException e) {
                    e.printStackTrace();
                }
            } else {
                FeedBridge.Companion.getInstance(mClientService.getContext()).onGoogleAnswered();
                mClientService.onServiceConnected(name, service);
                mConnectionName = name;
            }
        } catch (RemoteException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onServiceDisconnected(ComponentName name) {
        if (mConnectionName != null) {
            mClientService.onServiceDisconnected(mConnectionName);
            mConnectionName = null;
        }
    }

    /** The companion or the Google app was updated: this link is dead for good, so make a new one. */
    @Override
    public void onBindingDied(ComponentName name) {
        onServiceDisconnected(name);
        new android.os.Handler(android.os.Looper.getMainLooper()).post(mClientService::rebind);
    }

    /** Called by TheLauncher Feed 1.3 and later when the Google app turns it away. */
    @Override
    public void onRefused() {
        FeedBridge.Companion.getInstance(mClientService.getContext()).onGoogleRefused();
    }

    @Override
    public void onNullBinding(ComponentName name) {
        onServiceDisconnected(name);
    }
}
