package com.servercandy.car.client;

import com.servercandy.car.entity.CarType;
import com.servercandy.car.entity.DayzCarEntity;
import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.render.entity.model.SinglePartEntityModel;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

public class DayzCarModel extends SinglePartEntityModel<DayzCarEntity> {
    public static final EntityModelLayer LAYER_LOCATION = new EntityModelLayer(Identifier.of("candy_car", "dayz_car"), "main");

    private final ModelPart root;
    private final Map<CarType.ModelStyle, ModelPart> bodyParts = new HashMap<>();

    private final ModelPart frontLeftWheel;
    private final ModelPart frontRightWheel;
    private final ModelPart midLeftWheel;
    private final ModelPart midRightWheel;
    private final ModelPart backLeftWheel;
    private final ModelPart backRightWheel;

    public DayzCarModel(ModelPart root) {
        this.root = root;

        this.bodyParts.put(CarType.ModelStyle.OFFROADER, root.getChild("body_offroader"));
        this.bodyParts.put(CarType.ModelStyle.SEDAN, root.getChild("body_sedan"));
        this.bodyParts.put(CarType.ModelStyle.HATCHBACK, root.getChild("body_hatchback"));
        this.bodyParts.put(CarType.ModelStyle.COUPE, root.getChild("body_coupe"));
        this.bodyParts.put(CarType.ModelStyle.PICKUP, root.getChild("body_pickup"));
        this.bodyParts.put(CarType.ModelStyle.POLICE, root.getChild("body_police"));
        this.bodyParts.put(CarType.ModelStyle.VAN, root.getChild("body_van"));
        this.bodyParts.put(CarType.ModelStyle.BUGGY, root.getChild("body_buggy"));
        this.bodyParts.put(CarType.ModelStyle.MILITARY_SUV, root.getChild("body_military_suv"));
        this.bodyParts.put(CarType.ModelStyle.TRUCK_6X6, root.getChild("body_truck"));

        this.frontLeftWheel = root.getChild("front_left_wheel");
        this.frontRightWheel = root.getChild("front_right_wheel");
        this.midLeftWheel = root.getChild("mid_left_wheel");
        this.midRightWheel = root.getChild("mid_right_wheel");
        this.backLeftWheel = root.getChild("back_left_wheel");
        this.backRightWheel = root.getChild("back_right_wheel");
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = new ModelData();
        ModelPartData root = modelData.getRoot();

        root.addChild("body_offroader", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-14.0F, -8.0F, -24.0F, 28, 4, 48)
                .uv(0, 54).cuboid(-16.0F, -9.0F, -26.0F, 32, 4, 3)
                .uv(72, 54).cuboid(-16.0F, -9.0F, 23.0F, 32, 4, 3)
                .uv(0, 64).cuboid(-13.0F, -15.0F, -24.0F, 26, 7, 16)
                .uv(90, 64).cuboid(-11.0F, -14.5F, -25.0F, 22, 6, 1)
                .uv(90, 72).cuboid(-13.0F, -15.5F, -8.5F, 26, 1.5F, 2)
                .uv(148, 64).cuboid(-14.0F, -23.5F, -8.0F, 2, 8.5F, 2)
                .uv(148, 76).cuboid(12.0F, -23.5F, -8.0F, 2, 8.5F, 2)
                .uv(90, 78).cuboid(-12.0F, -24.0F, -8.0F, 24, 1.5F, 2)
                .uv(0, 90).cuboid(-14.0F, -24.0F, -8.0F, 28, 2, 23)
                .uv(104, 90).cuboid(-14.0F, -23.5F, 1.0F, 2, 7.5F, 2)
                .uv(114, 90).cuboid(12.0F, -23.5F, 1.0F, 2, 7.5F, 2)
                .uv(124, 90).cuboid(-14.0F, -23.5F, 9.0F, 2, 15.5F, 6)
                .uv(142, 90).cuboid(12.0F, -23.5F, 9.0F, 2, 15.5F, 6)
                .uv(0, 117).cuboid(-13.0F, -15.5F, 15.0F, 26, 7.5F, 2)
                .uv(74, 117).cuboid(-12.0F, -24.0F, 15.0F, 24, 1.5F, 2)
                .uv(0, 138).cuboid(-14.0F, -15.5F, -8.0F, 2, 7.5F, 17)
                .uv(44, 138).cuboid(12.0F, -15.5F, -8.0F, 2, 7.5F, 17)
                .uv(160, 0).cuboid(-4.0F, -17.0F, 17.0F, 8, 8, 4)
                .uv(190, 20).cuboid(-2.0F, -15.0F, 21.0F, 4, 4, 1)
                .uv(88, 138).cuboid(2.0F, -12.0F, -4.0F, 9, 4, 8)
                .uv(124, 138).cuboid(2.0F, -20.0F, 3.0F, 9, 8, 2)
                .uv(88, 152).cuboid(-11.0F, -12.0F, -4.0F, 9, 4, 8)
                .uv(124, 152).cuboid(-11.0F, -20.0F, 3.0F, 9, 8, 2)
                .uv(150, 138).cuboid(4.0F, -18.0F, -7.0F, 5, 5, 1)
                .uv(150, 146).cuboid(6.0F, -14.0F, -7.0F, 1, 4, 1),
                ModelTransform.NONE
        );

        root.addChild("body_sedan", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-13.0F, -8.0F, -26.0F, 26, 4, 52)
                .uv(0, 58).cuboid(-14.0F, -8.5F, -28.0F, 28, 4, 2)
                .uv(62, 58).cuboid(-14.0F, -8.5F, 26.0F, 28, 4, 2)
                .uv(0, 66).cuboid(-12.0F, -14.0F, -26.0F, 24, 6, 18)
                .uv(90, 64).cuboid(-10.0F, -13.5F, -26.5F, 20, 5, 1)
                .uv(90, 72).cuboid(-12.0F, -14.5F, -7.5F, 24, 1.5F, 2)
                .uv(148, 64).cuboid(-13.0F, -21.5F, -7.0F, 2, 7.5F, 2)
                .uv(148, 76).cuboid(11.0F, -21.5F, -7.0F, 2, 7.5F, 2)
                .uv(90, 78).cuboid(-11.0F, -22.0F, -7.0F, 22, 1.5F, 2)
                .uv(0, 92).cuboid(-13.0F, -22.0F, -7.0F, 26, 2, 18)
                .uv(104, 90).cuboid(-13.0F, -21.5F, 1.5F, 2, 6, 2)
                .uv(114, 90).cuboid(11.0F, -21.5F, 1.5F, 2, 6, 2)
                .uv(124, 90).cuboid(-13.0F, -21.5F, 10.0F, 2, 13.5F, 4)
                .uv(142, 90).cuboid(11.0F, -21.5F, 10.0F, 2, 13.5F, 4)
                .uv(0, 117).cuboid(-12.0F, -14.0F, 14.0F, 24, 6, 12)
                .uv(0, 138).cuboid(-13.0F, -14.5F, -8.0F, 2, 6.5F, 18)
                .uv(44, 138).cuboid(11.0F, -14.5F, -8.0F, 2, 6.5F, 18)
                .uv(88, 138).cuboid(2.0F, -12.0F, -4.0F, 8, 4, 7)
                .uv(124, 138).cuboid(2.0F, -19.0F, 2.0F, 8, 7, 2)
                .uv(88, 152).cuboid(-10.0F, -12.0F, -4.0F, 8, 4, 7)
                .uv(124, 152).cuboid(-10.0F, -19.0F, 2.0F, 8, 7, 2)
                .uv(0, 166).cuboid(-10.0F, -12.0F, 5.0F, 20, 4, 7)
                .uv(56, 166).cuboid(-10.0F, -19.0F, 11.0F, 20, 7, 2)
                .uv(150, 138).cuboid(4.0F, -17.0F, -6.5F, 5, 5, 1)
                .uv(150, 146).cuboid(6.0F, -14.0F, -6.5F, 1, 3, 1),
                ModelTransform.NONE
        );

        root.addChild("body_hatchback", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-13.0F, -8.0F, -23.0F, 26, 4, 44)
                .uv(0, 54).cuboid(-14.0F, -8.5F, -24.5F, 28, 4, 2)
                .uv(62, 54).cuboid(-14.0F, -8.5F, 20.5F, 28, 4, 2)
                .uv(0, 64).cuboid(-12.0F, -14.0F, -23.0F, 24, 6, 14)
                .uv(90, 64).cuboid(-10.0F, -13.5F, -23.5F, 20, 5, 1)
                .uv(90, 72).cuboid(-12.0F, -14.5F, -8.5F, 24, 1.5F, 2)
                .uv(148, 64).cuboid(-13.0F, -21.5F, -8.0F, 2, 7.5F, 2)
                .uv(148, 76).cuboid(11.0F, -21.5F, -8.0F, 2, 7.5F, 2)
                .uv(90, 78).cuboid(-11.0F, -22.0F, -8.0F, 22, 1.5F, 2)
                .uv(0, 90).cuboid(-13.0F, -22.0F, -8.0F, 26, 2, 21)
                .uv(104, 90).cuboid(-13.0F, -21.5F, 0.0F, 2, 6, 2)
                .uv(114, 90).cuboid(11.0F, -21.5F, 0.0F, 2, 6, 2)
                .uv(124, 90).cuboid(-13.0F, -21.5F, 7.0F, 2, 13.5F, 6)
                .uv(142, 90).cuboid(11.0F, -21.5F, 7.0F, 2, 13.5F, 6)
                .uv(0, 117).cuboid(-12.0F, -14.0F, 13.0F, 24, 6, 7)
                .uv(74, 117).cuboid(-11.0F, -22.0F, 13.0F, 22, 1.5F, 2)
                .uv(0, 138).cuboid(-13.0F, -14.5F, -9.0F, 2, 6.5F, 16)
                .uv(44, 138).cuboid(11.0F, -14.5F, -9.0F, 2, 6.5F, 16)
                .uv(88, 138).cuboid(2.0F, -12.0F, -4.0F, 8, 4, 7)
                .uv(124, 138).cuboid(2.0F, -19.0F, 2.0F, 8, 7, 2)
                .uv(88, 152).cuboid(-10.0F, -12.0F, -4.0F, 8, 4, 7)
                .uv(124, 152).cuboid(-10.0F, -19.0F, 2.0F, 8, 7, 2)
                .uv(0, 166).cuboid(-10.0F, -12.0F, 5.0F, 20, 4, 6)
                .uv(56, 166).cuboid(-10.0F, -19.0F, 10.0F, 20, 7, 2)
                .uv(150, 138).cuboid(4.0F, -17.0F, -7.5F, 5, 5, 1)
                .uv(150, 146).cuboid(6.0F, -14.0F, -7.5F, 1, 3, 1),
                ModelTransform.NONE
        );

        root.addChild("body_coupe", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-13.0F, -7.0F, -25.0F, 26, 4, 50)
                .uv(0, 56).cuboid(-14.5F, -7.0F, -27.0F, 29, 2, 2)
                .uv(64, 56).cuboid(-14.0F, -7.5F, 24.5F, 28, 3, 2)
                .uv(0, 64).cuboid(-12.0F, -12.5F, -25.0F, 24, 5.5F, 17)
                .uv(90, 64).cuboid(-10.0F, -12.0F, -25.5F, 20, 4, 1)
                .uv(90, 72).cuboid(-11.5F, -13.0F, -8.0F, 23, 1.5F, 2)
                .uv(148, 64).cuboid(-12.5F, -19.5F, -7.5F, 2, 7, 2)
                .uv(148, 76).cuboid(10.5F, -19.5F, -7.5F, 2, 7, 2)
                .uv(90, 78).cuboid(-10.5F, -20.0F, -7.5F, 21, 1.5F, 2)
                .uv(0, 90).cuboid(-12.5F, -20.0F, -7.5F, 25, 2, 14)
                .uv(124, 90).cuboid(-12.5F, -19.5F, 6.0F, 2, 12.5F, 8)
                .uv(145, 90).cuboid(10.5F, -19.5F, 6.0F, 2, 12.5F, 8)
                .uv(0, 117).cuboid(-12.0F, -12.5F, 14.0F, 24, 5.5F, 10)
                .uv(104, 90).cuboid(-9.0F, -16.0F, 19.0F, 2, 3.5F, 2)
                .uv(114, 90).cuboid(7.0F, -16.0F, 19.0F, 2, 3.5F, 2)
                .uv(0, 180).cuboid(-13.0F, -17.0F, 18.0F, 26, 1, 4)
                .uv(0, 138).cuboid(-12.5F, -13.0F, -8.0F, 2, 6, 14)
                .uv(44, 138).cuboid(10.5F, -13.0F, -8.0F, 2, 6, 14)
                .uv(88, 138).cuboid(2.0F, -10.0F, -3.0F, 8, 3, 8)
                .uv(124, 138).cuboid(2.0F, -18.0F, 4.0F, 8, 8, 2)
                .uv(88, 152).cuboid(-10.0F, -10.0F, -3.0F, 8, 3, 8)
                .uv(124, 152).cuboid(-10.0F, -18.0F, 4.0F, 8, 8, 2)
                .uv(150, 138).cuboid(4.0F, -15.0F, -6.0F, 5, 5, 1)
                .uv(150, 146).cuboid(6.0F, -12.0F, -6.0F, 1, 3, 1),
                ModelTransform.NONE
        );

        root.addChild("body_pickup", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-14.0F, -8.0F, -30.0F, 28, 4, 34)
                .uv(0, 40).cuboid(-14.0F, -8.0F, 4.0F, 28, 4, 32)
                .uv(0, 78).cuboid(-15.0F, -9.0F, -32.0F, 30, 4, 2)
                .uv(66, 78).cuboid(-15.0F, -9.0F, 36.0F, 30, 4, 2)
                .uv(0, 86).cuboid(-13.0F, -15.0F, -30.0F, 26, 7, 22)
                .uv(98, 86).cuboid(-11.0F, -14.5F, -30.5F, 22, 6, 1)
                .uv(98, 94).cuboid(-13.0F, -15.5F, -8.5F, 26, 1.5F, 2)
                .uv(148, 64).cuboid(-14.0F, -23.5F, -8.0F, 2, 8.5F, 2)
                .uv(148, 76).cuboid(12.0F, -23.5F, -8.0F, 2, 8.5F, 2)
                .uv(98, 100).cuboid(-12.0F, -24.0F, -8.0F, 24, 1.5F, 2)
                .uv(0, 118).cuboid(-14.0F, -24.0F, -8.0F, 28, 2, 16)
                .uv(90, 118).cuboid(-13.0F, -23.5F, 6.0F, 26, 15.5F, 2)
                .uv(0, 138).cuboid(-14.0F, -15.5F, -8.0F, 2, 7.5F, 16)
                .uv(40, 138).cuboid(12.0F, -15.5F, -8.0F, 2, 7.5F, 16)
                .uv(0, 164).cuboid(-13.0F, -9.0F, 8.0F, 26, 2, 28)
                .uv(0, 196).cuboid(-14.0F, -15.0F, 8.0F, 2, 6, 28)
                .uv(62, 196).cuboid(12.0F, -15.0F, 8.0F, 2, 6, 28)
                .uv(148, 118).cuboid(-13.0F, -15.0F, 35.0F, 26, 6, 2)
                .uv(110, 164).cuboid(7.0F, -12.0F, 10.0F, 5, 3, 24)
                .uv(170, 164).cuboid(-12.0F, -12.0F, 10.0F, 5, 3, 24)
                .uv(80, 138).cuboid(2.0F, -12.0F, -4.0F, 9, 4, 8)
                .uv(116, 138).cuboid(2.0F, -20.0F, 3.0F, 9, 8, 2)
                .uv(140, 138).cuboid(-11.0F, -12.0F, -4.0F, 9, 4, 8)
                .uv(176, 138).cuboid(-11.0F, -20.0F, 3.0F, 9, 8, 2)
                .uv(200, 138).cuboid(4.0F, -18.0F, -7.0F, 5, 5, 1)
                .uv(200, 146).cuboid(6.0F, -14.0F, -7.0F, 1, 4, 1),
                ModelTransform.NONE
        );

        root.addChild("body_police", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-13.0F, -8.0F, -26.0F, 26, 4, 52)
                .uv(0, 58).cuboid(-14.0F, -8.5F, -28.0F, 28, 4, 2)
                .uv(62, 58).cuboid(-14.0F, -8.5F, 26.0F, 28, 4, 2)
                .uv(158, 50).cuboid(-10.0F, -13.0F, -29.0F, 20, 6, 2)
                .uv(0, 66).cuboid(-12.0F, -14.0F, -26.0F, 24, 6, 18)
                .uv(90, 64).cuboid(-10.0F, -13.5F, -26.5F, 20, 5, 1)
                .uv(90, 72).cuboid(-12.0F, -14.5F, -7.5F, 24, 1.5F, 2)
                .uv(148, 64).cuboid(-13.0F, -21.5F, -7.0F, 2, 7.5F, 2)
                .uv(148, 76).cuboid(11.0F, -21.5F, -7.0F, 2, 7.5F, 2)
                .uv(90, 78).cuboid(-11.0F, -22.0F, -7.0F, 22, 1.5F, 2)
                .uv(0, 92).cuboid(-13.0F, -22.0F, -7.0F, 26, 2, 18)
                .uv(160, 35).cuboid(-9.0F, -23.5F, 1.0F, 18, 1.5F, 4)
                .uv(160, 43).cuboid(-8.0F, -25.0F, 1.5F, 7, 1.5F, 3)
                .uv(185, 43).cuboid(1.0F, -25.0F, 1.5F, 7, 1.5F, 3)
                .uv(104, 90).cuboid(-13.0F, -21.5F, 1.5F, 2, 6, 2)
                .uv(114, 90).cuboid(11.0F, -21.5F, 1.5F, 2, 6, 2)
                .uv(124, 90).cuboid(-13.0F, -21.5F, 10.0F, 2, 13.5F, 4)
                .uv(142, 90).cuboid(11.0F, -21.5F, 10.0F, 2, 13.5F, 4)
                .uv(0, 117).cuboid(-12.0F, -14.0F, 14.0F, 24, 6, 12)
                .uv(0, 138).cuboid(-13.0F, -14.5F, -8.0F, 2, 6.5F, 18)
                .uv(44, 138).cuboid(11.0F, -14.5F, -8.0F, 2, 6.5F, 18)
                .uv(88, 138).cuboid(2.0F, -12.0F, -4.0F, 8, 4, 7)
                .uv(124, 138).cuboid(2.0F, -19.0F, 2.0F, 8, 7, 2)
                .uv(88, 152).cuboid(-10.0F, -12.0F, -4.0F, 8, 4, 7)
                .uv(124, 152).cuboid(-10.0F, -19.0F, 2.0F, 8, 7, 2)
                .uv(0, 166).cuboid(-10.0F, -12.0F, 5.0F, 20, 4, 7)
                .uv(56, 166).cuboid(-10.0F, -19.0F, 11.0F, 20, 7, 2)
                .uv(150, 138).cuboid(4.0F, -17.0F, -6.5F, 5, 5, 1)
                .uv(150, 146).cuboid(6.0F, -14.0F, -6.5F, 1, 3, 1),
                ModelTransform.NONE
        );

        root.addChild("body_van", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-14.0F, -8.0F, -25.0F, 28, 4, 50)
                .uv(0, 56).cuboid(-15.0F, -9.0F, -26.5F, 30, 4, 2)
                .uv(66, 56).cuboid(-15.0F, -9.0F, 24.5F, 30, 4, 2)
                .uv(0, 64).cuboid(-13.0F, -16.0F, -25.0F, 26, 8, 6)
                .uv(66, 64).cuboid(-11.0F, -15.0F, -25.5F, 22, 6, 1)
                .uv(66, 72).cuboid(-13.0F, -16.5F, -20.0F, 26, 1.5F, 2)
                .uv(148, 64).cuboid(-14.0F, -24.5F, -20.0F, 2, 8.5F, 2)
                .uv(148, 76).cuboid(12.0F, -24.5F, -20.0F, 2, 8.5F, 2)
                .uv(66, 76).cuboid(-12.0F, -25.0F, -20.0F, 24, 1.5F, 2)
                .uv(0, 81).cuboid(-14.0F, -25.0F, -20.0F, 28, 2, 44)
                .uv(160, 50).cuboid(-3.0F, -27.0F, -10.0F, 6, 2, 6)
                .uv(0, 128).cuboid(-14.0F, -16.5F, -19.0F, 2, 8.5F, 13)
                .uv(34, 128).cuboid(12.0F, -16.5F, -19.0F, 2, 8.5F, 13)
                .uv(0, 152).cuboid(-14.0F, -24.0F, -6.0F, 2, 16, 29)
                .uv(65, 152).cuboid(12.0F, -24.0F, -6.0F, 2, 16, 29)
                .uv(130, 152).cuboid(-13.0F, -24.0F, 23.0F, 26, 16, 2)
                .uv(68, 128).cuboid(2.0F, -12.0F, -14.0F, 9, 4, 8)
                .uv(104, 128).cuboid(2.0F, -20.0F, -7.0F, 9, 8, 2)
                .uv(128, 128).cuboid(-11.0F, -12.0F, -14.0F, 9, 4, 8)
                .uv(164, 128).cuboid(-11.0F, -20.0F, -7.0F, 9, 8, 2)
                .uv(0, 200).cuboid(4.0F, -12.0F, 2.0F, 7, 4, 16)
                .uv(48, 200).cuboid(-11.0F, -12.0F, 2.0F, 7, 4, 16)
                .uv(188, 128).cuboid(4.0F, -18.0F, -17.0F, 5, 5, 1)
                .uv(188, 136).cuboid(6.0F, -14.0F, -17.0F, 1, 4, 1),
                ModelTransform.NONE
        );

        root.addChild("body_buggy", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-12.0F, -6.0F, -24.0F, 24, 3, 48)
                .uv(0, 54).cuboid(-13.0F, -9.0F, -26.0F, 26, 4, 3)
                .uv(62, 54).cuboid(-12.0F, -8.0F, 23.0F, 24, 3, 2)
                .uv(90, 64).cuboid(-10.0F, -12.0F, -25.5F, 4, 4, 2)
                .uv(104, 64).cuboid(6.0F, -12.0F, -25.5F, 4, 4, 2)
                .uv(0, 64).cuboid(-10.0F, -12.0F, -24.0F, 20, 6, 16)
                .uv(90, 72).cuboid(-10.0F, -13.0F, -8.0F, 20, 2, 2)
                .uv(0, 138).cuboid(-12.0F, -10.0F, -8.0F, 2, 4, 14)
                .uv(44, 138).cuboid(10.0F, -10.0F, -8.0F, 2, 4, 14)
                .uv(148, 64).cuboid(-11.0F, -20.0F, -7.0F, 2, 8, 2)
                .uv(148, 76).cuboid(9.0F, -20.0F, -7.0F, 2, 8, 2)
                .uv(90, 78).cuboid(-9.0F, -20.0F, -7.0F, 18, 2, 2)
                .uv(104, 90).cuboid(-11.0F, -20.0F, -7.0F, 2, 2, 13)
                .uv(104, 106).cuboid(9.0F, -20.0F, -7.0F, 2, 2, 13)
                .uv(136, 90).cuboid(-11.0F, -20.0F, 5.0F, 2, 14, 2)
                .uv(146, 90).cuboid(9.0F, -20.0F, 5.0F, 2, 14, 2)
                .uv(90, 84).cuboid(-9.0F, -20.0F, 5.0F, 18, 2, 2)
                .uv(160, 60).cuboid(-10.5F, -17.0F, 7.0F, 2, 11, 9)
                .uv(185, 60).cuboid(8.5F, -17.0F, 7.0F, 2, 11, 9)
                .uv(0, 117).cuboid(-11.0F, -8.0F, 6.0F, 22, 2, 17)
                .uv(160, 35).cuboid(-6.0F, -15.0F, 8.0F, 12, 7, 10)
                .uv(160, 85).cuboid(-8.0F, -18.0F, 10.0F, 2, 9, 3)
                .uv(175, 85).cuboid(6.0F, -18.0F, 10.0F, 2, 9, 3)
                .uv(88, 138).cuboid(1.5F, -9.0F, -3.0F, 7, 3, 7)
                .uv(124, 138).cuboid(1.5F, -17.0F, 3.0F, 7, 8, 2)
                .uv(88, 152).cuboid(-8.5F, -9.0F, -3.0F, 7, 3, 7)
                .uv(124, 152).cuboid(-8.5F, -17.0F, 3.0F, 7, 8, 2)
                .uv(150, 138).cuboid(3.0F, -15.0F, -5.0F, 4, 4, 1)
                .uv(150, 146).cuboid(4.5F, -12.0F, -5.0F, 1, 4, 1),
                ModelTransform.NONE
        );

        root.addChild("body_military_suv", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-15.0F, -8.0F, -26.0F, 30, 4, 52)
                .uv(0, 58).cuboid(-16.0F, -9.5F, -28.0F, 32, 5, 3)
                .uv(72, 58).cuboid(-12.0F, -16.0F, -29.0F, 24, 8, 2)
                .uv(0, 196).cuboid(-16.0F, -9.5F, 25.0F, 32, 5, 3)
                .uv(0, 68).cuboid(-14.0F, -16.0F, -26.0F, 28, 8, 18)
                .uv(94, 68).cuboid(-12.0F, -15.5F, -27.0F, 24, 7, 1)
                .uv(94, 78).cuboid(-14.0F, -16.5F, -8.5F, 28, 1.5F, 2)
                .uv(156, 64).cuboid(-15.0F, -24.5F, -8.0F, 3, 8.5F, 3)
                .uv(156, 78).cuboid(12.0F, -24.5F, -8.0F, 3, 8.5F, 3)
                .uv(94, 84).cuboid(-12.0F, -25.0F, -8.0F, 24, 2.5F, 3)
                .uv(0, 96).cuboid(-15.0F, -25.0F, -8.0F, 30, 2, 28)
                .uv(166, 35).cuboid(-6.0F, -26.5F, 3.0F, 12, 1.5F, 12)
                .uv(0, 138).cuboid(-15.0F, -16.5F, -8.0F, 2, 8.5F, 19)
                .uv(44, 138).cuboid(13.0F, -16.5F, -8.0F, 2, 8.5F, 19)
                .uv(118, 96).cuboid(-15.0F, -24.5F, 11.0F, 2, 16.5F, 9)
                .uv(142, 96).cuboid(13.0F, -24.5F, 11.0F, 2, 16.5F, 9)
                .uv(0, 168).cuboid(-14.0F, -24.5F, 19.0F, 28, 16.5F, 2)
                .uv(88, 138).cuboid(2.0F, -12.0F, -4.0F, 9, 4, 8)
                .uv(124, 138).cuboid(2.0F, -20.0F, 3.0F, 9, 8, 2)
                .uv(88, 152).cuboid(-11.0F, -12.0F, -4.0F, 9, 4, 8)
                .uv(124, 152).cuboid(-11.0F, -20.0F, 3.0F, 9, 8, 2)
                .uv(62, 168).cuboid(-11.0F, -12.0F, 7.0F, 22, 4, 8)
                .uv(124, 168).cuboid(-11.0F, -20.0F, 14.0F, 22, 8, 2)
                .uv(150, 138).cuboid(4.0F, -18.0F, -7.0F, 5, 5, 1)
                .uv(150, 146).cuboid(6.0F, -14.0F, -7.0F, 1, 4, 1),
                ModelTransform.NONE
        );

        root.addChild("body_truck", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-16.0F, -9.0F, -38.0F, 32, 4, 42)
                .uv(0, 48).cuboid(-16.0F, -9.0F, 4.0F, 32, 4, 44)
                .uv(0, 98).cuboid(-17.0F, -11.0F, -40.5F, 34, 6, 3)
                .uv(76, 98).cuboid(-13.0F, -18.0F, -41.5F, 26, 9, 2)
                .uv(134, 98).cuboid(-17.0F, -11.0F, 47.5F, 34, 5, 2)
                .uv(0, 110).cuboid(-13.0F, -18.0F, -38.0F, 26, 9, 22)
                .uv(98, 110).cuboid(-11.0F, -17.5F, -39.0F, 22, 8, 1)
                .uv(98, 120).cuboid(-13.0F, -18.0F, -16.0F, 26, 1.5F, 3)
                .uv(154, 64).cuboid(-16.0F, -26.5F, -16.0F, 3, 10.5F, 3)
                .uv(154, 78).cuboid(13.0F, -26.5F, -16.0F, 3, 10.5F, 3)
                .uv(98, 126).cuboid(-14.0F, -27.0F, -16.0F, 28, 2.5F, 3)
                .uv(148, 0).cuboid(-16.0F, -27.0F, -16.0F, 32, 2, 22)
                .uv(160, 35).cuboid(-16.5F, -34.0F, 4.5F, 2, 25, 2)
                .uv(0, 143).cuboid(-16.0F, -18.0F, -15.0F, 2, 9, 20)
                .uv(46, 143).cuboid(14.0F, -18.0F, -15.0F, 2, 9, 20)
                .uv(94, 143).cuboid(-16.0F, -26.5F, 4.0F, 32, 17.5F, 2)
                .uv(0, 174).cuboid(-16.0F, -12.0F, 7.0F, 32, 3, 20)
                .uv(0, 198).cuboid(-16.0F, -12.0F, 27.0F, 32, 3, 20)
                .uv(104, 174).cuboid(-16.0F, -28.0F, 7.0F, 32, 10, 20)
                .uv(104, 205).cuboid(-16.0F, -28.0F, 27.0F, 32, 10, 20)
                .uv(0, 222).cuboid(-16.0F, -18.0F, 7.0F, 2, 6, 20)
                .uv(46, 222).cuboid(-16.0F, -18.0F, 27.0F, 2, 6, 20)
                .uv(168, 25).cuboid(14.0F, -18.0F, 7.0F, 2, 6, 20)
                .uv(168, 52).cuboid(14.0F, -18.0F, 27.0F, 2, 6, 20)
                .uv(158, 110).cuboid(-15.0F, -18.0F, 7.0F, 30, 6, 2)
                .uv(162, 120).cuboid(-15.0F, -18.0F, 46.0F, 30, 6, 2)
                .uv(210, 174).cuboid(9.0F, -15.0F, 9.0F, 5, 3, 18)
                .uv(210, 196).cuboid(-14.0F, -15.0F, 9.0F, 5, 3, 18)
                .uv(164, 143).cuboid(2.0F, -14.0F, -10.0F, 10, 4, 9)
                .uv(164, 157).cuboid(2.0F, -23.0F, -2.0F, 10, 9, 2)
                .uv(204, 143).cuboid(-12.0F, -14.0F, -10.0F, 10, 4, 9)
                .uv(204, 157).cuboid(-12.0F, -23.0F, -2.0F, 10, 9, 2)
                .uv(230, 110).cuboid(5.0F, -20.0F, -13.0F, 6, 6, 1)
                .uv(230, 120).cuboid(7.5F, -16.0F, -13.0F, 1, 5, 1),
                ModelTransform.NONE
        );

        ModelPartData flw = root.addChild("front_left_wheel", ModelPartBuilder.create(), ModelTransform.pivot(14.5F, -5.0F, -16.0F));
        buildRoundWheel(flw, true);

        ModelPartData frw = root.addChild("front_right_wheel", ModelPartBuilder.create(), ModelTransform.pivot(-14.5F, -5.0F, -16.0F));
        buildRoundWheel(frw, false);

        ModelPartData mlw = root.addChild("mid_left_wheel", ModelPartBuilder.create(), ModelTransform.pivot(16.5F, -5.0F, 16.0F));
        buildRoundWheel(mlw, true);

        ModelPartData mrw = root.addChild("mid_right_wheel", ModelPartBuilder.create(), ModelTransform.pivot(-16.5F, -5.0F, 16.0F));
        buildRoundWheel(mrw, false);

        ModelPartData blw = root.addChild("back_left_wheel", ModelPartBuilder.create(), ModelTransform.pivot(14.5F, -5.0F, 14.0F));
        buildRoundWheel(blw, true);

        ModelPartData brw = root.addChild("back_right_wheel", ModelPartBuilder.create(), ModelTransform.pivot(-14.5F, -5.0F, 14.0F));
        buildRoundWheel(brw, false);

        return TexturedModelData.of(modelData, 256, 256);
    }

    private static void buildRoundWheel(ModelPartData wheel, boolean leftSide) {
        float x = leftSide ? 0.0F : -4.0F;
        float hubX = leftSide ? 3.2F : -4.2F;

        for (int i = 0; i < 6; i++) {
            float angle = (float) (i * Math.PI / 6.0);
            wheel.addChild("tire_" + (i * 30), ModelPartBuilder.create()
                    .uv(160, 0).cuboid(x, -4.8F, -1.3F, 4.0F, 9.6F, 2.6F),
                    ModelTransform.rotation(angle, 0.0F, 0.0F)
            );
        }

        wheel.addChild("hub", ModelPartBuilder.create()
                .uv(190, 20).cuboid(hubX, -2.5F, -2.5F, 1.0F, 5.0F, 5.0F),
                ModelTransform.NONE
        );
    }

    @Override
    public ModelPart getPart() {
        return this.root;
    }

    @Override
    public void setAngles(DayzCarEntity entity, float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch) {
        CarType type = entity.getCarType();
        CarType.ModelStyle activeStyle = type.getModelStyle();

        for (Map.Entry<CarType.ModelStyle, ModelPart> entry : this.bodyParts.entrySet()) {
            entry.getValue().visible = (entry.getKey() == activeStyle);
        }

        float steering = entity.getSteeringAngle();
        this.frontLeftWheel.yaw = steering * 0.45f;
        this.frontRightWheel.yaw = steering * 0.45f;

        float roll = entity.getWheelRotation();
        this.frontLeftWheel.pitch = roll;
        this.frontRightWheel.pitch = roll;
        this.backLeftWheel.pitch = roll;
        this.backRightWheel.pitch = roll;

        boolean is6Wheels = type.is6Wheeler();
        this.midLeftWheel.visible = is6Wheels;
        this.midRightWheel.visible = is6Wheels;
        if (is6Wheels) {
            this.midLeftWheel.pitch = roll;
            this.midRightWheel.pitch = roll;
            this.frontLeftWheel.pivotZ = -26.0F;
            this.frontRightWheel.pivotZ = -26.0F;
            this.frontLeftWheel.pivotX = 16.5F;
            this.frontRightWheel.pivotX = -16.5F;
            this.midLeftWheel.pivotZ = 16.0F;
            this.midRightWheel.pivotZ = 16.0F;
            this.midLeftWheel.pivotX = 16.5F;
            this.midRightWheel.pivotX = -16.5F;
            this.backLeftWheel.pivotZ = 36.0F;
            this.backRightWheel.pivotZ = 36.0F;
            this.backLeftWheel.pivotX = 16.5F;
            this.backRightWheel.pivotX = -16.5F;
        } else if (activeStyle == CarType.ModelStyle.PICKUP) {
            this.frontLeftWheel.pivotZ = -18.0F;
            this.frontRightWheel.pivotZ = -18.0F;
            this.frontLeftWheel.pivotX = 14.5F;
            this.frontRightWheel.pivotX = -14.5F;
            this.backLeftWheel.pivotZ = 22.0F;
            this.backRightWheel.pivotZ = 22.0F;
            this.backLeftWheel.pivotX = 14.5F;
            this.backRightWheel.pivotX = -14.5F;
        } else {
            this.frontLeftWheel.pivotZ = -16.0F;
            this.frontRightWheel.pivotZ = -16.0F;
            this.frontLeftWheel.pivotX = 14.5F;
            this.frontRightWheel.pivotX = -14.5F;
            this.backLeftWheel.pivotZ = 14.0F;
            this.backRightWheel.pivotZ = 14.0F;
            this.backLeftWheel.pivotX = 14.5F;
            this.backRightWheel.pivotX = -14.5F;
        }
    }
}
