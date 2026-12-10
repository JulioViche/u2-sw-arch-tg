' Agrega (o regenera) al modelo físico PowerDesigner las tablas Mashup y el diagrama 08_Mashup, y lo exporta a PNG.
' Uso (cscript de 32 bits): %WINDIR%\SysWOW64\cscript.exe //NoLogo generar_fisico_mashup.vbs "<modelo.pdm>" "<plan.txt>"
' El plan se genera con: python plan_fisico.py <plan.txt> <Migrar_Mashup_*.sql> <Migrar_Perfil_Admin_*.sql>
Option Explicit
Const TAG = "MASHUP"
Const DIAGRAMA = "08_Mashup"
Dim app, m, path, plan, lin, f, t, c, r, j, d, lista, o, padre, hija, col, colPadre
path = WScript.Arguments(0)
plan = LeerPlan(WScript.Arguments(1))
Set app = CreateObject("PowerDesigner.Application")
Set m = app.OpenModel(path, 0)

' Limpieza de una ejecución anterior.
lista = Array()
For Each d In m.PhysicalDiagrams
    If d.Name = DIAGRAMA Then ReDim Preserve lista(UBound(lista) + 1) : Set lista(UBound(lista)) = d
Next
For Each o In lista : o.Delete : Next
BorrarEtiquetados m.References
For Each t In m.Tables : BorrarEtiquetados t.Columns : Next
BorrarEtiquetados m.Tables

For Each lin In plan
    f = Split(lin, "|")
    Select Case f(0)
        Case "T"
            Set t = m.Tables.CreateNew() : t.Name = f(1) : t.Code = f(1) : t.Comment = TAG
        Case "C", "A"
            Set t = Tabla(f(1))
            If Columna(t, f(2)) Is Nothing Then
                Set c = t.Columns.CreateNew() : c.Name = f(2) : c.Code = f(2) : c.Comment = TAG : c.DataType = f(3)
                If f(0) = "C" Then
                    If f(4) = "1" Then c.Primary = True
                    If f(5) = "1" Then c.Mandatory = True
                End If
            End If
        Case "R"
            Set hija = Tabla(f(1)) : Set padre = Tabla(f(3))
            Set col = Columna(hija, f(2)) : Set colPadre = Columna(padre, f(4))
            Set r = m.References.CreateNew() : r.Comment = TAG
            Set r.ParentTable = padre : Set r.ChildTable = hija
            r.Name = "fk_" & f(1) & "_" & f(2) : r.Code = r.Name
            ' PowerDesigner migra la clave del padre creando una columna nueva; se enlaza la columna real y se borra la migrada.
            For Each j In r.Joins
                Dim migrada : Set migrada = j.ChildTableColumn
                Set j.ParentTableColumn = colPadre
                Set j.ChildTableColumn = col
                If Not migrada Is Nothing Then
                    If migrada.Name <> col.Name Then migrada.Delete
                End If
            Next
    End Select
Next

Set d = m.PhysicalDiagrams.CreateNew() : d.Name = DIAGRAMA : d.Code = DIAGRAMA
For Each t In m.Tables
    If t.Comment = TAG Or t.Name = "Cliente" Or t.Name = "Cuenta" Or t.Name = "Credenciales" Then d.AttachObject t
Next
d.CompleteLinks
d.AutoLayout
d.RedrawAllViews
d.ExportImage Left(path, Len(path) - 4) & "_" & DIAGRAMA & ".png"
m.Save path, False, "" : m.Close False
WScript.Echo "Modelo físico actualizado: " & path

Function Tabla(nombre)
    Dim x
    For Each x In m.Tables
        If LCase(x.Code) = LCase(nombre) Or LCase(x.Name) = LCase(nombre) Then Set Tabla = x : Exit Function
    Next
    Err.Raise vbObjectError + 1, , "No existe la tabla " & nombre
End Function
Function Columna(tabla, nombre)
    Dim x : Set Columna = Nothing
    For Each x In tabla.Columns
        If LCase(x.Code) = LCase(nombre) Then Set Columna = x : Exit Function
    Next
End Function
Sub BorrarEtiquetados(coleccion)
    Dim x, l : l = Array()
    For Each x In coleccion
        If x.Comment = TAG Then ReDim Preserve l(UBound(l) + 1) : Set l(UBound(l)) = x
    Next
    For Each x In l : x.Delete : Next
End Sub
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
