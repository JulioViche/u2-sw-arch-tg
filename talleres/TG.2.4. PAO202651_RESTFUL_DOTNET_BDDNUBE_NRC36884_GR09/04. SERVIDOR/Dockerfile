FROM mcr.microsoft.com/dotnet/sdk:10.0 AS build
WORKDIR /src
COPY EurekaBank.Api/EurekaBank.Api.csproj EurekaBank.Api/
RUN dotnet restore EurekaBank.Api/EurekaBank.Api.csproj
COPY EurekaBank.Api/ EurekaBank.Api/
RUN dotnet publish EurekaBank.Api/EurekaBank.Api.csproj --configuration Release --no-restore --output /app/publish /p:UseAppHost=false

FROM mcr.microsoft.com/dotnet/aspnet:10.0
WORKDIR /app
COPY --from=build /app/publish ./
ENV ASPNETCORE_HTTP_PORTS=8080
EXPOSE 8080
ENTRYPOINT ["dotnet", "EurekaBank.Api.dll"]
