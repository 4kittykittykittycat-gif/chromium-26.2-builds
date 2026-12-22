package eagler.oneclient.mods;

import eagler.oneclient.Module;

/** ConfirmDisconnect: asks before leaving a world or server. */
public final class ConfirmDisconnect extends Module {
   public ConfirmDisconnect() {
      super("confirmdisconnect", "Confirm Disconnect", "Ask before leaving a world or server.", Category.QOL, "ConfirmDisconnect", true);
   }
}
