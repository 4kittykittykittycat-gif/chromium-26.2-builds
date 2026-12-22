package net.fabricmc.loader.api.metadata;
public interface ModDependency {
   Kind getKind();
   String getModId();
   enum Kind { DEPENDS, RECOMMENDS, SUGGESTS, CONFLICTS, BREAKS }
}
