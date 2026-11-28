package si.um.feri.momcilovic.net;

import si.um.feri.momcilovic.model.Fleet;

/** Everything the setup and game screens share about one LAN match. */
public class NetSession {

    public final NetConnection connection;
    public final boolean isHost;
    public final String localName;
    public String remoteName = "Opponent";

    /** The local player's ships. The opponent's fleet is never sent over the network. */
    public final Fleet fleet = new Fleet();

    public NetSession(NetConnection connection, boolean isHost, String localName) {
        this.connection = connection;
        this.isHost = isHost;
        this.localName = localName;
    }

    /** Index 0 is always the host, so both machines order players identically. */
    public String[] playerNames() {
        return isHost ? new String[]{localName, remoteName} : new String[]{remoteName, localName};
    }

    public int localIndex() {
        return isHost ? 0 : 1;
    }

    public void close() {
        connection.close();
    }
}
