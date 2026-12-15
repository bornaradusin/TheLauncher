package amirz.aidlbridge;

interface IBridgeCallback {
    oneway void onServiceConnected(in ComponentName name, in IBinder service);

    oneway void onServiceDisconnected(in ComponentName name);

    /** The Google app refused the link (it took that from launchers that aren't system apps). */
    oneway void onRefused();
}
