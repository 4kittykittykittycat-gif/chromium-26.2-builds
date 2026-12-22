package eagler.oneclient.mods;

import eagler.oneclient.Module;

/** No Chat Restrictions: ignore server/profile-side chat restrictions (your own chat options still apply). */
public final class NoChatRestrictions extends Module {
   public NoChatRestrictions() {
      super("nochatrestrictions", "No Chat Restrictions", "Chat even when your profile is flagged as restricted.", Category.UTILITY, "No Chat Restrictions", true);
   }
}
