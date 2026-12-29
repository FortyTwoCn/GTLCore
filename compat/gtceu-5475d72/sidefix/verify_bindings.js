// Test-only script run during recipe reload in the isolated server.
(() => {
    const bindings = {
        DraggableScrollableWidgetGroup: DraggableScrollableWidgetGroup,
        SceneWidget: SceneWidget,
        GTFluidBuilder: GTFluidBuilder,
        GTItems: GTItems,
        GTMaterialBlocks: GTMaterialBlocks,
        GTMaterialItems: GTMaterialItems,
        GTMachineUtils: GTMachineUtils
    }
    Object.keys(bindings).forEach(name => {
        if (bindings[name] == null) throw new Error("Missing server binding " + name)
    })
    if (GTItems.ELECTRIC_MOTOR_LV == null) throw new Error("Missing registered GT motor")
    console.info("SIDE_TEST PASS 7 bindings and GTItems.ELECTRIC_MOTOR_LV")
})()
