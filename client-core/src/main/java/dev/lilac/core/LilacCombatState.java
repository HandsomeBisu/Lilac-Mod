package dev.lilac.core;

/** Damage-confirmed combos and the two-second reach readout from reference mvg/bda. */
public final class LilacCombatState {
    private int target=-1,combo;
    private double reach;
    private long attackAt,reachAt;
    public void attack(int id,double distance,boolean validReach,long now){if(target!=id)combo=0;target=id;attackAt=now;if(validReach){reach=distance;reachAt=now;}}
    public void hurt(int id,int playerId,long now){if(id==playerId)combo=0;else if(id==target && now-attackAt<500 && now>=attackAt)combo++;}
    public int combo(long now){if(now-attackAt>2000)combo=0;return combo;}
    public double reach(long now){if(now-reachAt>2000)reach=0;return reach;}
    public void reset(){target=-1;combo=0;reach=0;attackAt=reachAt=0;}
}
