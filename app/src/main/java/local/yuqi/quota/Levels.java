package local.yuqi.quota;
final class Levels {
    static final int[] COLORS={0xff4ade80,0xfff6cb57,0xfffb923c,0xffff6470};
    static int index(int remaining){
        if(remaining<0||remaining>=50)return 0;
        if(remaining>=20)return 1;
        return remaining>=10?2:3;
    }
}
