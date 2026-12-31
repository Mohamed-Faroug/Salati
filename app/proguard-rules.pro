# Room stores prayer enum names, and the same keys are used in JSON and CSV.
-keep enum dev.salati.Salah { *; }
-keep enum dev.salati.Place { *; }
-keep enum dev.salati.Status { *; }
# WorkManager persists the worker class name between updates.
-keep class dev.salati.DailyWorker { public <init>(...); }
