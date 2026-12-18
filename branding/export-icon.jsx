var f = new File("C:/Users/ASUS/AndroidStudioProjects/DailyPlanner/branding/DailyPlanner-Icon.svg");
var doc = app.open(f);
app.activeDocument = doc;
var baseLayer = doc.layers[0];
var defs = [
 ["01-background","01 - Background"],
 ["02-shadow","02 - Soft shadow"],
 ["03-calendar","03 - Calendar body"],
 ["04-tasks","04 - Tasks and schedule"],
 ["05-completion","05 - Focus and completion badge"],
 ["06-details","06 - Finishing details"]
];
for (var i=0; i<defs.length; i++) {
 var layer = doc.layers.add();
 layer.name = defs[i][1];
 var group = doc.groupItems.getByName(defs[i][0]);
 group.move(layer, ElementPlacement.PLACEATBEGINNING);
}
if (baseLayer.pageItems.length===0) baseLayer.remove();
var ai = new File("C:/Users/ASUS/AndroidStudioProjects/DailyPlanner/branding/DailyPlanner-Icon-Layered.ai");
var aiOpts = new IllustratorSaveOptions();
aiOpts.pdfCompatible = true;
aiOpts.embedICCProfile = true;
doc.saveAs(ai, aiOpts);
var sizes = [48,72,96,144,192,512,1024];
var folders = ["mipmap-mdpi","mipmap-hdpi","mipmap-xhdpi","mipmap-xxhdpi","mipmap-xxxhdpi","branding","branding"];
for (var j=0; j<sizes.length; j++) {
 var out = new File("C:/Users/ASUS/AndroidStudioProjects/DailyPlanner/app/src/main/res/"+folders[j]+"/ic_launcher_flat.png");
 if (j>=5) out = new File("C:/Users/ASUS/AndroidStudioProjects/DailyPlanner/branding/DailyPlanner-Icon-"+sizes[j]+".png");
 var opt = new ExportOptionsPNG24();
 opt.antiAliasing = true;
 opt.transparency = false;
 opt.artBoardClipping = true;
 opt.horizontalScale = sizes[j]/1024*100;
 opt.verticalScale = sizes[j]/1024*100;
 doc.exportFile(out, ExportType.PNG24, opt);
}
var check = new File("C:/Users/ASUS/AndroidStudioProjects/DailyPlanner/branding/layer-check.txt");
check.open("w");
check.writeln("Document: "+doc.name);
check.writeln("Layers: "+doc.layers.length);
for (var k=0; k<doc.layers.length; k++) check.writeln((k+1)+". "+doc.layers[k].name);
check.close();
doc.close(SaveOptions.DONOTSAVECHANGES);