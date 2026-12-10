' Agrega (o regenera) en los modelos PowerDesigner de un taller los diagramas Mashup CU_*, DA_* y DS_*
' y exporta cada uno como PNG junto a su modelo. Los objetos creados llevan Comment = "MASHUP".
' Uso (cscript de 32 bits): %WINDIR%\SysWOW64\cscript.exe //NoLogo generar_diagramas_mashup.vbs "<03. DIAGRAMAS UML>" "<plan.txt>"
' El plan se genera con: python spec_mashup.py <TG.2.x> <plan.txt>
Option Explicit
Const TAG = "MASHUP"
Dim app, uml, plan, m, d, path
If WScript.Arguments.Count <> 2 Then WScript.Echo "Uso: generar_diagramas_mashup.vbs <carpeta UML> <plan.txt>" : WScript.Quit 2
uml = WScript.Arguments(0)
plan = LeerPlan(WScript.Arguments(1))
Set app = CreateObject("PowerDesigner.Application")

' ---------- Casos de uso ----------
path = uml & "\01_CASOS_DE_USO\GR09_CasosUso.oom"
Set m = app.OpenModel(path, 0)
BorrarDiagramas m.UseCaseDiagrams, "CU_"
BorrarEtiquetados Array(m.UseCaseAssociations, m.Dependencies, m.Generalizations, m.UseCases, m.Actors)
Dim usuario, admin, frank, osrm, actores, ucs, lin, f, u, sa, su, se, y, syms, k, dep
Set usuario = PorNombre(m.Actors, "Usuario bancario")
If usuario Is Nothing Then Err.Raise vbObjectError + 1, , "No existe el actor 'Usuario bancario' en " & path
Set admin = Nuevo(m.Actors, "Administrador")
Set frank = Nuevo(m.Actors, "Frankfurter API")
Set osrm = Nuevo(m.Actors, "OSRM y OpenStreetMap")
Set actores = CreateObject("Scripting.Dictionary")
actores.Add "Usuario bancario", usuario : actores.Add "Administrador", admin
Set ucs = CreateObject("Scripting.Dictionary")
Dim orden() : ReDim orden(-1)
For Each lin In plan
    f = Split(lin, "|")
    If f(0) = "CU" Then
        Set u = Nuevo(m.UseCases, "CU-" & Mid(f(2), 3) & " " & f(3)) : u.Code = f(2)
        ucs.Add f(1), u
        ReDim Preserve orden(UBound(orden) + 1) : orden(UBound(orden)) = f(1) & "|" & f(4)
        Set d = m.UseCaseDiagrams.CreateNew() : d.Name = "CU_" & f(1) : d.Code = d.Name
        Set sa = Poner(d, actores(f(4)), -12000, 0)
        Set su = Poner(d, u, 12000, 0)
        Enlazar d, m.UseCaseAssociations, actores(f(4)), u, sa, su, ""
        If f(1) = "Conversion" Then Set se = Poner(d, frank, 34000, 0) : Enlazar d, m.UseCaseAssociations, u, frank, su, se, ""
        If f(1) = "Agencias" Then Set se = Poner(d, osrm, 34000, 0) : Enlazar d, m.UseCaseAssociations, u, osrm, su, se, ""
        Exportar d, path
    End If
Next
Set d = m.UseCaseDiagrams.CreateNew() : d.Name = "CU_Mashup" : d.Code = d.Name
Set syms = CreateObject("Scripting.Dictionary")
syms.Add "Usuario bancario", Poner(d, usuario, -26000, 9000)
syms.Add "Administrador", Poner(d, admin, -40000, -21000)
syms.Add "Frankfurter API", Poner(d, frank, 28000, 27000)
syms.Add "OSRM y OpenStreetMap", Poner(d, osrm, 28000, 0)
y = 27000
For Each k In orden
    f = Split(k, "|")
    syms.Add f(0), Poner(d, ucs(f(0)), 0, y) : y = y - 9000
    Enlazar d, m.UseCaseAssociations, actores(f(1)), ucs(f(0)), syms(f(1)), syms(f(0)), ""
Next
Enlazar d, m.UseCaseAssociations, ucs("Conversion"), frank, syms("Conversion"), syms("Frankfurter API"), ""
Enlazar d, m.UseCaseAssociations, ucs("Agencias"), osrm, syms("Agencias"), syms("OSRM y OpenStreetMap"), ""
Enlazar d, m.Generalizations, admin, usuario, syms("Administrador"), syms("Usuario bancario"), "Administrador es un usuario bancario"
Set dep = Enlazar(d, m.Dependencies, ucs("Comprobante"), ucs("PagoQr"), syms("Comprobante"), syms("PagoQr"), "Comprobante extiende el pago QR")
dep.Stereotype = "extend"
Enderezar d
Exportar d, path
m.Save path, False, "" : m.Close False

' ---------- Actividad ----------
path = uml & "\02_ACTIVIDAD\GR09_Actividad.oom"
Set m = app.OpenModel(path, 0)
BorrarDiagramas m.ActivityDiagrams, "DA_"
BorrarEtiquetados Array(m.Flows, m.Activities, m.Decisions, m.Starts, m.Ends)
Dim pasos, paso, prev, prevS, first, firstS, act, s, dec, decS, ok, okS, er, erS, fin, finS
For Each lin In plan
    f = Split(lin, "|")
    If f(0) = "DA" Then
        Set d = m.ActivityDiagrams.CreateNew() : d.Name = f(1) : d.Code = f(1)
        y = 30000
        Set prev = Nuevo(m.Starts, "Inicio " & f(1)) : Set prevS = Poner(d, prev, 0, y) : y = y - 8000
        Set first = Nothing
        For Each paso In Split(f(3), ";")
            Set act = Nuevo(m.Activities, paso) : Set s = Poner(d, act, 0, y) : y = y - 8000
            Enlazar d, m.Flows, prev, act, prevS, s, ""
            If first Is Nothing Then Set first = act : Set firstS = s
            Set prev = act : Set prevS = s
        Next
        Set dec = Nuevo(m.Decisions, ChrW(191) & "Flujo v" & ChrW(225) & "lido? " & f(1)) : Set decS = Poner(d, dec, 0, y)
        Enlazar d, m.Flows, prev, dec, prevS, decS, ""
        Set er = Nuevo(m.Activities, "Mostrar error: " & f(1)) : Set erS = Poner(d, er, 24000, y)
        y = y - 9000
        Set ok = Nuevo(m.Activities, f(2)) : Set okS = Poner(d, ok, 0, y)
        Set fin = Nuevo(m.Ends, "Fin " & f(1)) : Set finS = Poner(d, fin, 0, y - 8000)
        Set dep = Enlazar(d, m.Flows, dec, ok, decS, okS, "") : dep.ConditionAlias = "S" & ChrW(237)
        Set dep = Enlazar(d, m.Flows, dec, er, decS, erS, "") : dep.ConditionAlias = "No"
        Set dep = Enlazar(d, m.Flows, er, first, erS, firstS, "") : dep.ConditionAlias = "Reintentar"
        Enlazar d, m.Flows, ok, fin, okS, finS, ""
        Enderezar d
        Exportar d, path
    End If
Next
m.Save path, False, "" : m.Close False

' ---------- Secuencia ----------
path = uml & "\03_SECUENCIA\GR09_Secuencia.oom"
Set m = app.OpenModel(path, 0)
BorrarDiagramas m.SequenceDiagrams, "DS_"
BorrarEtiquetados Array(m.Messages, m.Objects, m.Actors)
Dim objs, osym, x, n, o, msg, ls, p, i
Set d = Nothing
For Each lin In plan
    f = Split(lin, "|")
    If f(0) = "DS" Then
        If Not d Is Nothing Then Exportar d, path
        Set d = m.SequenceDiagrams.CreateNew() : d.Name = f(1) : d.Code = f(1)
        Set objs = CreateObject("Scripting.Dictionary") : Set osym = CreateObject("Scripting.Dictionary")
        x = -6000 : y = -9000 : i = 1
        For Each n In Split(f(2), ";")
            Set o = PorNombre(m.Actors, n) : If o Is Nothing Then Set o = Nuevo(m.Actors, n)
            objs.Add n, o : osym.Add n, Poner(d, o, x, 0) : x = x + 22000
        Next
        For Each n In Split(f(3), ";")
            Set o = PorNombre(m.Objects, n) : If o Is Nothing Then Set o = Nuevo(m.Objects, n)
            objs.Add n, o : osym.Add n, Poner(d, o, x, 0) : x = x + 22000
        Next
    ElseIf f(0) = "M" Then
        Set msg = m.Messages.CreateNew() : msg.Comment = TAG : msg.Name = f(3)
        Set msg.Object1 = objs(f(1)) : Set msg.Object2 = objs(f(2))
        msg.ControlFlow = f(4) : msg.SequenceNumber = CStr(i)
        ' PowerDesigner ignora la posición: ubica el mensaje después del último que toca sus líneas de vida.
        d.AttachLinkObject msg, osym(f(1)), osym(f(2))
        i = i + 1
    End If
Next
Exportar d, path
m.Save path, False, "" : m.Close False
WScript.Echo "Diagramas Mashup generados en " & uml

' ---------- utilidades ----------
Function LeerPlan(archivo)
    Dim st, txt, out, l
    Set st = CreateObject("ADODB.Stream") : st.Type = 2 : st.Charset = "utf-8" : st.Open : st.LoadFromFile archivo
    txt = st.ReadText : st.Close
    out = Array()
    For Each l In Split(Replace(txt, vbCr, ""), vbLf)
        If Len(l) > 0 Then ReDim Preserve out(UBound(out) + 1) : out(UBound(out)) = l
    Next
    LeerPlan = out
End Function
Function Nuevo(coleccion, nombre)
    Dim o : Set o = coleccion.CreateNew()
    o.Name = nombre : o.Code = Codigo(nombre) : o.Comment = TAG
    Set Nuevo = o
End Function
Function Codigo(t)
    Dim r : Set r = New RegExp : r.Global = True : r.Pattern = "[^A-Za-z0-9]" : Codigo = Left(r.Replace(t, "_"), 60)
End Function
Function PorNombre(coleccion, nombre)
    Dim o : Set PorNombre = Nothing
    For Each o In coleccion
        If o.Name = nombre Then Set PorNombre = o : Exit Function
    Next
End Function
Function Poner(diagrama, obj, px, py)
    Dim sym, pt : Set sym = diagrama.AttachObject(obj)
    Set pt = sym.Position : pt.x = px : pt.y = py : sym.Position = pt
    Set Poner = sym
End Function
Function Enlazar(diagrama, coleccion, desde, hacia, sDesde, sHacia, nombre)
    Dim l : Set l = coleccion.CreateNew() : l.Comment = TAG
    If nombre <> "" Then l.Name = nombre
    Set l.Object1 = desde : Set l.Object2 = hacia
    diagrama.AttachLinkObject l, sDesde, sHacia
    Set Enlazar = l
End Function
Sub BorrarDiagramas(coleccion, prefijo)
    ' Solo los diagramas Mashup: los de la línea base (Login, Deposito, ...) no se tocan.
    Dim lista, dd : lista = Array()
    For Each dd In coleccion
        If InStr("|Mashup|Conversion|PagoQr|Comprobante|Agencias|Perfil|AdminQr|Clientes|", "|" & Mid(dd.Name, Len(prefijo) + 1) & "|") > 0 And Left(dd.Name, Len(prefijo)) = prefijo Then
            ReDim Preserve lista(UBound(lista) + 1) : Set lista(UBound(lista)) = dd
        End If
    Next
    For Each dd In lista : dd.Delete : Next
End Sub
Sub BorrarEtiquetados(colecciones)
    Dim c, o, lista
    For Each c In colecciones
        lista = Array()
        For Each o In c
            If o.Comment = TAG Then ReDim Preserve lista(UBound(lista) + 1) : Set lista(UBound(lista)) = o
        Next
        For Each o In lista : o.Delete : Next
    Next
End Sub
Sub Exportar(diagrama, modelo)
    Dim png : diagrama.RedrawAllViews
    png = Left(modelo, Len(modelo) - 4) & "_" & diagrama.Name & ".png"
    diagrama.ExportImage png
    WScript.Echo "  " & png
End Sub
Sub Enderezar(diagrama)
    ' Enlaces rectos, como en ajustar_diagrama_casos_uso.vbs: evita que el retorno se superponga al flujo principal.
    Dim sym, pts
    For Each sym In diagrama.Symbols
        If InStr(LCase(sym.ClassName), "flow") + InStr(LCase(sym.ClassName), "association") + InStr(LCase(sym.ClassName), "generalization") + InStr(LCase(sym.ClassName), "dependency") > 0 Then
            Set pts = sym.ListOfPoints
            Do While pts.Count > 2 : pts.Remove 1 : Loop
            sym.AutomaticRoutingState = 0 : sym.CornerStyle = 0
        End If
    Next
End Sub
Sub AgrandarMarco(diagrama)
    ' El marco de interacción nuevo es corto; los mensajes ubicados bajo su borde vuelven a la posición por omisión.
    Dim sym, r
    For Each sym In diagrama.Symbols
        If sym.ClassName = "Interaction Symbol" Then
            Set r = sym.Rect : r.Bottom = -120000 : r.Right = 200000 : sym.Rect = r
        End If
    Next
End Sub
