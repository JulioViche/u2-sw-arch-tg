FROM mcr.microsoft.com/dotnet/sdk:10.0 AS build
WORKDIR /src
COPY WSServidorSOAP_DotNet_GR09.csproj ./
RUN dotnet restore WSServidorSOAP_DotNet_GR09.csproj
COPY . .
RUN dotnet publish WSServidorSOAP_DotNet_GR09.csproj --configuration Release --no-restore --output /app/publish /p:UseAppHost=false

FROM mcr.microsoft.com/dotnet/aspnet:10.0
WORKDIR /app
COPY --from=build /app/publish ./
EXPOSE 8733
ENTRYPOINT ["dotnet", "WSServidorSOAP_DotNet_GR09.dll"]
