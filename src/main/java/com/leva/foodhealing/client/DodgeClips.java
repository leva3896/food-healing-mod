package com.leva.foodhealing.client;

import com.leva.foodhealing.dodge.DodgeAction;

/** Original poses in degrees, model pixels and blocks. Positive hip flexion is expressed
 * as negative model X; positive knee flexion folds the calf behind the thigh. */
public enum DodgeClips {
    ROLL("roll",24), SIDE("side",16), BACK("back",16);

    public record Limb(float pitch, float spread, float bend) {}
    public record Key(float weight, float pitch, float bank, float lift, float chest, float neck,
                      float shift, Limb leadArm, Limb trailArm, Limb leadLeg, Limb trailLeg, float twist) {
        Key withWeight(float amount) {
            return new Key(amount, pitch, bank, lift, chest, neck, shift, leadArm, trailArm,
                    leadLeg, trailLeg, twist);
        }

        /** Retain the original constructor for registered weapon samplers. */
        public Key(float weight, float pitch, float bank, float lift, float chest, float neck, float shift,
                   Limb leadArm, Limb trailArm, Limb leadLeg, Limb trailLeg) {
            this(weight,pitch,bank,lift,chest,neck,shift,leadArm,trailArm,leadLeg,trailLeg,0);
        }
    }
    private final Track track;

    DodgeClips(String name, int duration) {
        String asset = "/assets/foodhealing/animations/dodge/" + name + ".csv";
        try (var stream = java.util.Objects.requireNonNull(DodgeClips.class.getResourceAsStream(asset), asset);
             var reader = new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8)) {
            track = Track.read(reader, duration);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Cannot read " + asset, e);
        }
    }

    public static DodgeClips select(DodgeAction action) {
        return switch (action.travel) {
            case ROLL -> ROLL;
            case SIDE -> SIDE;
            case BACK -> BACK;
        };
    }

    public Key sample(float tick) { return track.sample(tick); }

    /** Immutable key track shared by packaged animations and the isolated pose editor. */
    public static final class Track {
        private static final int CHANNELS = 20;
        private final float[][] keys, slopes;

        public static Track read(java.io.Reader input, int duration) throws java.io.IOException {
            var reader = new java.io.BufferedReader(input);
            if (reader.readLine() == null) throw new java.io.IOException("Missing dodge track header");
            var rows = new java.util.ArrayList<float[]>();
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split(",", -1);
                if (fields.length != CHANNELS + 1) throw new java.io.IOException("Invalid dodge key width");
                float[] row = new float[fields.length];
                for (int i = 0; i < fields.length; i++) {
                    row[i] = Float.parseFloat(fields[i]);
                    if (!Float.isFinite(row[i])) throw new java.io.IOException("Non-finite dodge key");
                }
                if (!rows.isEmpty() && row[0] <= rows.get(rows.size()-1)[0])
                    throw new java.io.IOException("Dodge keys must advance in time");
                rows.add(row);
            }
            if (rows.size() < 2 || rows.get(0)[0] != 0 || rows.get(rows.size()-1)[0] != duration)
                throw new java.io.IOException("Dodge track duration mismatch");
            return new Track(rows.toArray(float[][]::new));
        }

        private Track(float[][] keys) {
            this.keys = keys;
            slopes = new float[keys.length][CHANNELS + 1];
            for (int i = 1; i < keys.length - 1; i++) {
                for (int c = 1; c <= CHANNELS; c++) {
                    float a = (keys[i][c]-keys[i-1][c]) / (keys[i][0]-keys[i-1][0]);
                    float b = (keys[i+1][c]-keys[i][c]) / (keys[i+1][0]-keys[i][0]);
                    if (a*b > 0) slopes[i][c] = 2*a*b/(a+b);
                }
            }
        }

        private static Limb limb(float[] v, int i) { return new Limb(v[i],v[i+1],v[i+2]); }

        public Key sample(float tick) {
            int i = 0;
            while (i < keys.length-2 && tick > keys[i+1][0]) i++;
            float dt = keys[i+1][0]-keys[i][0];
            float u = Math.max(0, Math.min(1,(tick-keys[i][0])/dt));
            float u2 = u*u, u3 = u2*u;
            float[] v = new float[CHANNELS+1];
            for (int c = 1; c <= CHANNELS; c++) {
                v[c] = (2*u3-3*u2+1)*keys[i][c] + (u3-2*u2+u)*dt*slopes[i][c]
                        + (-2*u3+3*u2)*keys[i+1][c] + (u3-u2)*dt*slopes[i+1][c];
            }
            return new Key(v[1],v[2],v[3],v[4],v[5],v[6],v[7],
                    limb(v,8),limb(v,11),limb(v,14),limb(v,17),v[20]);
        }
    }
}
